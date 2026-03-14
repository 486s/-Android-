package com.example.myapplication.util.tfidf;

import com.example.myapplication.model.knowledge.KnowledgeItem;
import com.example.myapplication.util.knowledge.TextVectorizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * TF-IDF向量化器（文本→向量）
 */
public class TFIDFVectorizer {
    private TextVectorizer textVectorizer = new TextVectorizer();
    private Map<String, Double> idfCache = new HashMap<>(); // IDF缓存
    private Set<String> vocabulary = new HashSet<>();       // 词汇表
    private int totalDocuments = 0;                         // 总文档数

    /**
     * 初始化（构建IDF词典）- 支持增量添加
     */
    public void init(List<String> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }

        // 增量添加文档数
        int newDocs = documents.size();
        totalDocuments += newDocs;

        Map<String, Set<String>> docWordsMap = new HashMap<>(); // 词→文档ID映射

        // 统计每个词出现在多少文档中
        for (int i = 0; i < documents.size(); i++) {
            List<String> tokens = textVectorizer.tokenize(documents.get(i));
            Set<String> uniqueTokens = new HashSet<>(tokens);

            for (String token : uniqueTokens) {
                docWordsMap.computeIfAbsent(token, k -> new HashSet<>()).add(String.valueOf(i));
            }
            vocabulary.addAll(tokens);
        }

        // 计算IDF: log(N/df + 1)，并合并到已有缓存
        for (Map.Entry<String, Set<String>> entry : docWordsMap.entrySet()) {
            String word = entry.getKey();
            int df = entry.getValue().size();
            double idf = Math.log((double) totalDocuments / df + 1);

            // 如果词汇已存在，需要重新计算IDF
            if (idfCache.containsKey(word)) {
                // 简化的IDF合并策略：取最大值
                double existingIdf = idfCache.get(word);
                idfCache.put(word, Math.max(existingIdf, idf));
            } else {
                idfCache.put(word, idf);
            }
        }
    }

    /**
     * 文本→TF-IDF向量
     */
    public double[] vectorize(String text) {
        if (vocabulary.isEmpty()) {
            return new double[0];
        }

        // 分词+计算TF
        List<String> tokens = textVectorizer.tokenize(text);
        List<TextVectorizer.TokenTF> tfList = textVectorizer.calculateTF(tokens);

        // 构建TF映射
        Map<String, Double> tfMap = new HashMap<>();
        for (TextVectorizer.TokenTF tf : tfList) {
            tfMap.put(tf.getToken(), tf.getTf());
        }

        // 生成向量（词汇表维度）
        double[] vector = new double[vocabulary.size()];
        int index = 0;
        for (String word : vocabulary) {
            double tf = tfMap.getOrDefault(word, 0.0);
            double idf = idfCache.getOrDefault(word, 0.0);
            vector[index++] = tf * idf; // TF-IDF = TF × IDF
        }

        return vector;
    }

    /**
     * 批量向量化知识库条目（不重复初始化）
     */
    public void vectorizeKnowledgeItems(List<KnowledgeItem> items) {
        // 只向量化，不重复调用init()
        for (KnowledgeItem item : items) {
            item.setVector(vectorize(item.getSearchableText()));
        }
    }

    public Set<String> getVocabulary() {
        return vocabulary;
    }
}
