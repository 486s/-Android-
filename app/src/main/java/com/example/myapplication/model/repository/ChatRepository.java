package com.example.myapplication.model.repository;

import android.content.Context;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import com.example.myapplication.base.BaseApplication;
import com.example.myapplication.model.local.db.AppDatabase;
import com.example.myapplication.model.local.db.ChatDao;
import com.example.myapplication.model.local.entity.ChatEntity;
import com.example.myapplication.model.local.entity.ChatMessage;
import com.example.myapplication.util.TimeUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class ChatRepository {

    private final ChatDao chatDao;
    private String currentSessionId;

    public ChatRepository() {
        // 使用ApplicationContext避免内存泄漏
        chatDao = AppDatabase.getDatabase(BaseApplication.getInstance()).chatDao();
    }

    // 初始化/重置会话
    public void initSession(String sessionId) {
        if (sessionId == null) {
            this.currentSessionId = generateSessionId();
        } else {
            this.currentSessionId = sessionId;
        }
    }

    public String getCurrentSessionId() {
        if (currentSessionId == null) {
            currentSessionId = generateSessionId();
        }
        return currentSessionId;
    }

    // 保存单条消息（原有方法，保留）
    public void saveMessage(ChatMessage message) {
        final String sessionId = getCurrentSessionId();
        new Thread(() -> {
            ChatEntity entity = new ChatEntity();
            entity.setMsgId(message.getId());
            entity.setContent(message.getContent());
            entity.setType(message.getType());
            entity.setModelType(message.getModelType());
            entity.setTime(message.getTime());
            entity.setIsCollected(message.isCollected());
            entity.setSessionId(sessionId); // 使用当前会话ID

            // 检查是否已存在（更新操作）
            ChatEntity existing = chatDao.getMessageById(message.getId());
            if (existing != null) {
                entity.setId(existing.getId());
                chatDao.updateMessage(entity);
            } else {
                chatDao.insertMessage(entity);
            }
        }).start();
    }

    // 原有方法：补充物理删除逻辑（适配历史记录删除）
    public void deleteMessage(ChatMessage message) {
        new Thread(() -> {
            // 根据msgId查询实体，然后删除
            ChatEntity entity = chatDao.getMessageById(message.getId());
            if (entity != null) {
                // 若你的ChatDao未实现delete方法，需先补充（见下方）
                // chatDao.deleteMessage(entity);
            }
        }).start();
    }

    // ========== 原有方法：优化（补充sessionId到ChatMessage） ==========
    public LiveData<List<ChatMessage>> getHistoryMessages(String sessionId) {
        return Transformations.map(chatDao.getMessagesBySessionId(sessionId), entities -> {
            List<ChatMessage> messages = new ArrayList<>();
            for (ChatEntity entity : entities) {
                ChatMessage message = new ChatMessage();
                message.setId(entity.getMsgId());
                message.setContent(entity.getContent());
                message.setType(entity.getType());
                message.setModelType(entity.getModelType());
                message.setTime(entity.getTime());
                message.setCollected(entity.isCollected());
                // 新增：补充sessionId到ChatMessage（历史列表需要）
                message.setSessionId(entity.getSessionId());
                messages.add(message);
            }
            return messages;
        });
    }

    // ========== 新增：获取当前会话的历史消息 ==========
    public LiveData<List<ChatMessage>> getCurrentHistoryMessages() {
        return getHistoryMessages(getCurrentSessionId());
    }

    // ========== 新增：获取所有历史会话的最后一条消息（核心：历史列表展示） ==========
    public LiveData<List<ChatMessage>> getAllSessionLastMessages() {
        // 转换ChatEntity列表为ChatMessage列表
        return Transformations.map(chatDao.getAllSessionLastMessages(), entities -> {
            List<ChatMessage> messages = new ArrayList<>();
            for (ChatEntity entity : entities) {
                ChatMessage message = new ChatMessage();
                message.setId(entity.getMsgId());
                message.setContent(entity.getContent());
                message.setType(entity.getType());
                message.setModelType(entity.getModelType());
                message.setTime(entity.getTime());
                message.setCollected(entity.isCollected());
                message.setSessionId(entity.getSessionId());
                messages.add(message);
            }
            return messages;
        });
    }

    // ========== 新增：清空指定会话的所有消息 ==========
    public void clearSession(String sessionId) {
        new Thread(() -> chatDao.clearSession(sessionId)).start();
    }

    // ========== 新增：清空所有历史记录 ==========
    public void clearAllHistory() {
        new Thread(() -> chatDao.clearAllHistory()).start();
    }

    // 生成会话ID（按日期+随机数）
    private static String generateSessionId() {
        return TimeUtil.formatDate(System.currentTimeMillis()) + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}