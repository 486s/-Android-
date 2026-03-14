package com.example.myapplication.util.knowledge;


import android.util.Log;
import com.example.myapplication.model.knowledge.KnowledgeBase;
import com.example.myapplication.model.knowledge.KnowledgeItem;
import com.example.myapplication.util.tfidf.CosineSimilarity;
import com.example.myapplication.util.tfidf.TFIDFVectorizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 知识库检索器（TF-IDF+余弦相似度检索）
 */
public class KnowledgeSearcher {
    private static final String TAG = "KnowledgeSearcher";
    private static final int TOP_K = 3; // 返回Top-3相似结果
    private static final double SIM_THRESHOLD = 0.01; // 降低阈值，便于调试
    private static TFIDFVectorizer vectorizer;
    private static CosineSimilarity similarity = new CosineSimilarity();
    private static boolean isInitialized = false;

    /**
     * 初始化检索器（预计算向量）
     */
    public static void init() {
        if (isInitialized) {
            Log.d(TAG, "init: 已初始化，跳过");
            return;
        }

        Log.d(TAG, "init: 开始初始化...");
        vectorizer = new TFIDFVectorizer();
        List<KnowledgeBase> allKB = KnowledgeLoader.getAllKnowledgeBases();

        Log.d(TAG, "init: 知识库数量 = " + (allKB != null ? allKB.size() : 0));

        // 收集所有文档构建词汇表
        List<String> allDocs = new ArrayList<>();
        int totalItems = 0;
        for (KnowledgeBase kb : allKB) {
            if (kb != null && kb.getItems() != null) {
                totalItems += kb.getItems().size();
                for (KnowledgeItem item : kb.getItems()) {
                    allDocs.add(item.getSearchableText());
                }
            }
        }
        Log.d(TAG, "init: 总文档数 = " + allDocs.size() + ", 总条目数 = " + totalItems);

        // 初始化TF-IDF并向量化所有文档
        vectorizer.init(allDocs);
        Log.d(TAG, "init: 词汇表大小 = " + vectorizer.getVocabulary().size());

        for (KnowledgeBase kb : allKB) {
            if (kb != null && kb.getItems() != null) {
                for (KnowledgeItem item : kb.getItems()) {
                    double[] vec = vectorizer.vectorize(item.getSearchableText());
                    item.setVector(vec);
                    Log.d(TAG, "init: 词条[" + item.getQuestion() + "] 向量维度 = " + (vec != null ? vec.length : 0));
                }
            }
        }

        isInitialized = true;
        Log.d(TAG, "init: 初始化完成");
    }

    /**
     * 检索相似知识
     * @param query 用户问题
     * @param category 知识库分类
     * @return 相似知识条目（Top-3）
     */
    public static List<KnowledgeItem> search(String query, String category) {
        Log.d(TAG, "search: query=" + query + ", category=" + category);

        if (!isInitialized) {
            Log.d(TAG, "search: 未初始化，调用init");
            init();
        }

        KnowledgeBase kb = KnowledgeLoader.getKnowledgeBase(category);
        if (kb == null || kb.getItems() == null || kb.getItems().isEmpty()) {
            Log.d(TAG, "search: 知识库为空");
            return new ArrayList<>();
        }

        Log.d(TAG, "search: 知识库条目数 = " + kb.getItems().size());

        // 问题向量化
        double[] queryVector = vectorizer.vectorize(query);
        Log.d(TAG, "search: query向量维度 = " + (queryVector != null ? queryVector.length : 0));

        // 添加保护：如果queryVector为空，使用默认检索
        if (queryVector == null || queryVector.length == 0) {
            Log.d(TAG, "search: 向量为空，返回默认前3条");
            return kb.getItems().subList(0, Math.min(3, kb.getItems().size()));
        }

        // 计算相似度并过滤
        List<KnowledgeItem> results = new ArrayList<>();
        for (KnowledgeItem item : kb.getItems()) {
            if (item.getVector() == null) {
                Log.w(TAG, "search: 词条向量为空 - " + item.getQuestion());
                continue;
            }

            double simScore = similarity.calculate(queryVector, item.getVector());
            Log.d(TAG, "search: " + item.getQuestion() + " 相似度 = " + simScore);

            if (simScore > SIM_THRESHOLD) {
                item.setSimilarityScore(simScore);
                results.add(item);
            }
        }

        Log.d(TAG, "search: 匹配结果数 = " + results.size());

        // 按相似度降序排序
        Collections.sort(results, new Comparator<KnowledgeItem>() {
            @Override
            public int compare(KnowledgeItem a, KnowledgeItem b) {
                return Double.compare(b.getSimilarityScore(), a.getSimilarityScore());
            }
        });

        // 返回Top-K
        int size = Math.min(TOP_K, results.size());
        return results.subList(0, size);
    }
}

