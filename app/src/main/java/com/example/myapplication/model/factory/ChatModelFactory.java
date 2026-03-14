package com.example.myapplication.model.factory;

import android.content.Context;

import com.example.myapplication.model.remote.api.ChatModel;
import com.example.myapplication.model.remote.api.DailyChatModel;
import com.example.myapplication.model.remote.api.MedicalChatModel;
import com.example.myapplication.model.remote.api.PsychologyChatModel;
import com.example.myapplication.model.remote.api.TFIDFRAGChatModel;

/**
 * 聊天模型工厂（支持RAG模式切换）
 */
public class ChatModelFactory {
    private static boolean enableRAG = true; // RAG开关
    private static Context appContext;
    private static ChatModel ragModelInstance;
    /**
     * 初始化工厂（Application中调用）
     */
    public static void init(Context context) {
        appContext = context.getApplicationContext();
    }

    /**
     * 切换RAG模式
     */
    public static void setEnableRAG(boolean enable) {
        enableRAG = enable;
    }

    /**
     * 创建模型（RAG模式下统一返回RAG模型）
     */
    public static ChatModel createModel(int modelType) {
        // RAG模式（核心改造点）
        if (enableRAG && appContext != null) {
            if (ragModelInstance == null) {
                ragModelInstance = new TFIDFRAGChatModel(appContext);
            }
            return ragModelInstance;
        }

        // 原有模式（兼容）
        switch (modelType) {
            case 0: return new PsychologyChatModel();
            case 1: return new DailyChatModel();
            case 2: return new MedicalChatModel();
            default: return new DailyChatModel();
        }
    }
}
