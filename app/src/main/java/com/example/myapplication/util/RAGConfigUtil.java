package com.example.myapplication.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * RAG模式配置工具（持久化存储开关状态）
 */
public class RAGConfigUtil {
    private static final String SP_NAME = "rag_config";
    private static final String KEY_RAG_ENABLE = "rag_enable";
    private static SharedPreferences sp;

    // 初始化（Application中调用）
    public static void init(Context context) {
        if (sp == null) {
            sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        }
    }

    // 设置RAG开关状态
    public static void setRAGEnable(boolean enable) {
        if (sp != null) {
            sp.edit().putBoolean(KEY_RAG_ENABLE, enable).apply();
            // 同步更新工厂类的开关
            com.example.myapplication.model.factory.ChatModelFactory.setEnableRAG(enable);
        }
    }

    // 获取RAG开关状态（默认开启）
    public static boolean isRAGEnable() {
        return sp != null ? sp.getBoolean(KEY_RAG_ENABLE, true) : true;
    }
}
