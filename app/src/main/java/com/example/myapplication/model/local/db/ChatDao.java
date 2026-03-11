package com.example.myapplication.model.local.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.example.myapplication.model.local.entity.ChatEntity;
import java.util.List;

@Dao
public interface ChatDao {
    // ========== 原有方法（保留） ==========
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertMessage(ChatEntity message);

    @Update
    void updateMessage(ChatEntity message);

    @Query("SELECT * FROM chat_entity WHERE sessionId = :sessionId ORDER BY time ASC")
    LiveData<List<ChatEntity>> getMessagesBySessionId(String sessionId);

    @Query("SELECT * FROM chat_entity WHERE msgId = :msgId LIMIT 1")
    ChatEntity getMessageById(String msgId);

    // ========== 修正+新增：历史记录核心方法（适配自增id） ==========
    /**
     * 查询所有会话的最后一条消息（核心：按自增id分组，取最新）
     * 修正：MAX(id) 替代 MAX(msgId)，因为id是自增主键，更可靠
     */
    @Query("SELECT * FROM chat_entity WHERE id IN (SELECT MAX(id) FROM chat_entity GROUP BY sessionId) ORDER BY time DESC")
    LiveData<List<ChatEntity>> getAllSessionLastMessages();

    /**
     * 清空某会话的所有消息
     */
    @Query("DELETE FROM chat_entity WHERE sessionId = :sessionId")
    void clearSession(String sessionId);

    /**
     * 清空所有历史记录
     */
    @Query("DELETE FROM chat_entity")
    void clearAllHistory();

    // 新增：查询所有会话的最后一条消息（历史列表核心）

}
