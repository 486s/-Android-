package com.example.myapplication.model.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "chat_entity")
public class ChatEntity {
    @PrimaryKey(autoGenerate = true)
    private int id; // 自增ID，作为主键

    private String msgId; // 消息唯一ID
    private String content; // 消息内容
    private int type; // 消息类型（1:用户/2:机器人）
    private int modelType; // 模型类型（0:心理/1:日常/2:疾病）
    private long time; // 发送时间
    private boolean isCollected; // 是否收藏
    private String sessionId; // 会话ID

    // ========== 原有getter/setter（修复setIsCollected命名错误） ==========
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getMsgId() { return msgId; }
    public void setMsgId(String msgId) { this.msgId = msgId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public int getType() { return type; }
    public void setType(int type) { this.type = type; }

    public int getModelType() { return modelType; }
    public void setModelType(int modelType) { this.modelType = modelType; }

    public long getTime() { return time; }
    public void setTime(long time) { this.time = time; }


    public boolean isCollected() { return isCollected; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    // ========== 新增：历史列表展示专用工具方法 ==========
    /**
     * 消息预览（截取前20字，避免列表过长）
     */
    public String getPreviewContent() {
        if (content == null || content.trim().isEmpty()) {
            return "无消息内容";
        }
        return content.length() <= 20 ? content : content.substring(0, 20) + "...";
    }

    /**
     * 时间格式化（转成 yyyy-MM-dd HH:mm 格式）
     */
    public String getFormatTime() {
        try {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm");
            return sdf.format(new java.util.Date(time));
        } catch (Exception e) {
            return "未知时间";
        }
    }

    /**
     * 模型类型转文字（适配你的modelType定义）
     */
    public String getModelTypeName() {
        switch (modelType) {
            case 0: return "心理顾问";
            case 1: return "日常顾问";
            case 2: return "疾病顾问";
            default: return "通用顾问";
        }
    }

    public void setIsCollected(boolean collected) {
        this.isCollected=collected;
    }
}
