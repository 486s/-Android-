package com.example.myapplication.model.remote.api;

import com.example.myapplication.model.local.entity.ChatMessage;
import java.util.List;

public interface ChatModel {
    interface Callback<T> {
        void onSuccess(T data);
        void onError(Throwable e);
    }

    // 发送消息（带历史上下文）
    void sendMessage(String content, List<ChatMessage> history, Callback<String> callback);
    
    // 取消请求
    void cancelRequest();
    
    // 获取模型名称
    String getModelName();

    // 获取模型类型
    int getModelType();
}
