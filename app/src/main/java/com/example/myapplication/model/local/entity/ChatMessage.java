package com.example.myapplication.model.local.entity;

import androidx.annotation.NonNull;

public class ChatMessage {
    public static final int TYPE_USER = 1; // 用户消息
    public static final int TYPE_ROBOT = 2; // 机器人消息

    private String id; // 消息唯一ID
    private String content; // 消息内容
    private int type; // 消息类型
    private int modelType; // 模型类型（0:心理/1:日常/2:疾病）
    private long time; // 发送时间
    private boolean isCollected; // 是否收藏

    // ========== 新增：会话ID（核心） ==========
    private String sessionId;

    // 原有构造方法（重载，兼容会话ID）
    public ChatMessage() {}

    public ChatMessage(@NonNull String id, String content, int type, int modelType, long time) {
        this.id = id;
        this.content = content;
        this.type = type;
        this.modelType = modelType;
        this.time = time;
    }

    // 新增：带会话ID的构造方法
    public ChatMessage(@NonNull String id, String content, int type, int modelType, long time, String sessionId) {
        this.id = id;
        this.content = content;
        this.type = type;
        this.modelType = modelType;
        this.time = time;
        this.sessionId = sessionId;
    }

    // ========== 新增：历史列表展示工具方法 ==========
    // 消息预览（截取前20字）
    public String getPreviewContent() {
        if (content == null || content.length() <= 20) return content;
        return content.substring(0, 20) + "...";
    }

    // 时间格式化（yyyy-MM-dd HH:mm）
    public String getFormatTime() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm")
                .format(new java.util.Date(time));
    }

    // 模型类型转文字
    public String getModelTypeName() {
        switch (modelType) {
            case 0: return "心理顾问";
            case 1: return "日常顾问";
            case 2: return "疾病顾问";
            default: return "未知模型";
        }
    }

    // ========== Getter/Setter（新增sessionId） ==========
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    // 原有Getter/Setter保持不变
    @NonNull
    public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getType() { return type; }
    public void setType(int type) { this.type = type; }
    public int getModelType() { return modelType; }
    public void setModelType(int modelType) { this.modelType = modelType; }
    public long getTime() { return time; }
    public void setTime(long time) { this.time = time; }
    public boolean isCollected() { return isCollected; }
    public void setCollected(boolean collected) { isCollected = collected; }
}