package com.example.myapplication.util.knowledge;


import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import com.example.myapplication.model.knowledge.KnowledgeBase;
import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * 知识库加载器（从Assets加载JSON知识库）
 */
public class KnowledgeLoader {
    private static final String KNOWLEDGE_PATH = "knowledge/";
    private static KnowledgeBase psychologicalKB; // 心理知识库
    private static KnowledgeBase medicalKB;       // 医疗知识库
    private static KnowledgeBase dailyKB;         // 日常知识库

    /**
     * 初始化加载所有知识库（Application中调用）
     */
    private static final String TAG = "KnowledgeLoader";  // 添加日志标签

    // ... loadAll 方法修改为:
    public static void loadAll(Context context) {
        Log.d(TAG, "开始加载知识库...");
        psychologicalKB = loadKnowledgeBase(context, "psychological.json");
        Log.d(TAG, "心理知识库加载结果: " + (psychologicalKB != null ? "成功, 条目数=" + psychologicalKB.getItems().size() : "失败"));

        medicalKB = loadKnowledgeBase(context, "medical.json");
        dailyKB = loadKnowledgeBase(context, "daily.json");
        Log.d(TAG, "知识库加载完成");
    }


    /**
     * 加载单个知识库文件
     */
    private static KnowledgeBase loadKnowledgeBase(Context context, String filename) {
        try {
            AssetManager assetManager = context.getAssets();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(assetManager.open(KNOWLEDGE_PATH + filename), "UTF-8")
            );

            Gson gson = new Gson();
            KnowledgeBase kb = gson.fromJson(reader, KnowledgeBase.class);
            reader.close();
            return kb;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 根据分类获取知识库
     */
    public static KnowledgeBase getKnowledgeBase(String category) {
        switch (category) {
            case "psychological":
                return psychologicalKB;
            case "medical":
                return medicalKB;
            case "daily":
                return dailyKB;
            default:
                return dailyKB;
        }
    }

    /**
     * 模型类型→知识库分类映射
     */
    public static String getCategoryByModelType(int modelType) {
        switch (modelType) {
            case 0: return "psychological"; // 心理顾问
            case 1: return "daily";         // 日常顾问
            case 2: return "medical";       // 疾病顾问
            default: return "daily";
        }
    }

    /**
     * 获取所有知识库
     */
    public static List<KnowledgeBase> getAllKnowledgeBases() {
        List<KnowledgeBase> bases = new ArrayList<>();
        if (psychologicalKB != null) bases.add(psychologicalKB);
        if (medicalKB != null) bases.add(medicalKB);
        if (dailyKB != null) bases.add(dailyKB);
        return bases;
    }
}
