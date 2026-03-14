package com.example.myapplication.util.knowledge;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 中文分词器 - 双字分词 (Bigram) + 关键词增强
 * 无需词典，对中文效果较好
 */
public class TextVectorizer {

    // 知识库关键词集合（用于增强匹配）
    private static final Set<String> KNOWN_KEYWORDS = new HashSet<>();

    // 静态初始化知识库关键词
    static {
        // 心理类
        KNOWN_KEYWORDS.add("焦虑");
        KNOWN_KEYWORDS.add("抑郁");
        KNOWN_KEYWORDS.add("失眠");
        KNOWN_KEYWORDS.add("压力");
        KNOWN_KEYWORDS.add("情绪");
        KNOWN_KEYWORDS.add("心理");
        KNOWN_KEYWORDS.add("烦躁");
        KNOWN_KEYWORDS.add("孤独");
        KNOWN_KEYWORDS.add("自卑");
        KNOWN_KEYWORDS.add("恐惧");
        KNOWN_KEYWORDS.add("强迫症");
        KNOWN_KEYWORDS.add("社交恐惧");
        KNOWN_KEYWORDS.add("产后抑郁");
        KNOWN_KEYWORDS.add("心理咨询");
        KNOWN_KEYWORDS.add("症状表现");
        KNOWN_KEYWORDS.add("怎么办");
        KNOWN_KEYWORDS.add("睡不着");
        KNOWN_KEYWORDS.add("心情不好");
        KNOWN_KEYWORDS.add("感觉压抑");

        // 医疗类
        KNOWN_KEYWORDS.add("感冒");
        KNOWN_KEYWORDS.add("发烧");
        KNOWN_KEYWORDS.add("咳嗽");
        KNOWN_KEYWORDS.add("头痛");
        KNOWN_KEYWORDS.add("胃痛");
        KNOWN_KEYWORDS.add("腹泻");
        KNOWN_KEYWORDS.add("高血压");
        KNOWN_KEYWORDS.add("糖尿病");
        KNOWN_KEYWORDS.add("用药");
        KNOWN_KEYWORDS.add("症状");
        KNOWN_KEYWORDS.add("疾病");
        KNOWN_KEYWORDS.add("医院");
        KNOWN_KEYWORDS.add("医生");
        KNOWN_KEYWORDS.add("检查");
        KNOWN_KEYWORDS.add("治疗");
        KNOWN_KEYWORDS.add("不舒服");

        // 日常类
        KNOWN_KEYWORDS.add("天气");
        KNOWN_KEYWORDS.add("旅游");
        KNOWN_KEYWORDS.add("购物");
        KNOWN_KEYWORDS.add("学习");
        KNOWN_KEYWORDS.add("工作");
    }

    /**
     * 中文分词 - 双字分词 (Bigram)
     * 效果示例："焦虑有哪些症状表现" → ["焦虑","虑有","有哪","哪些","些症","症状","状表","表现"]
     */
    public List<String> tokenize(String text) {
        if (text == null || text.isEmpty()) {
            return new ArrayList<>();
        }

        // 清理特殊字符，只保留中文、英文、数字
        String cleanText = text.replaceAll("[^\\u4e00-\\u9fa5a-zA-Z0-9]", "");

        List<String> tokens = new ArrayList<>();

        // 1. 先提取已知的关键词（优先匹配）
        for (String keyword : KNOWN_KEYWORDS) {
            if (cleanText.contains(keyword)) {
                tokens.add(keyword);
            }
        }

        // 2. 双字分词（相邻两个字为一组）
        for (int i = 0; i < cleanText.length() - 1; i++) {
            char c1 = cleanText.charAt(i);
            char c2 = cleanText.charAt(i + 1);

            // 只处理中文
            if (isChinese(c1) && isChinese(c2)) {
                String bigram = String.valueOf(c1) + c2;
                tokens.add(bigram);
            } else if (isEnglish(c1)) {
                // 英文按单词处理（从当前位置开始收集连续英文字符）
                StringBuilder word = new StringBuilder();
                int j = i;
                while (j < cleanText.length() && isEnglish(cleanText.charAt(j))) {
                    word.append(cleanText.charAt(j));
                    j++;
                }
                if (word.length() > 0) {
                    tokens.add(word.toString().toLowerCase());
                    i = j - 1; // 跳过已处理的英文字符
                }
            }
        }

        // 去重
        Set<String> uniqueTokens = new HashSet<>(tokens);
        return new ArrayList<>(uniqueTokens);
    }

    /**
     * 判断是否为中文字符
     */
    private boolean isChinese(char c) {
        return c >= '\u4e00' && c <= '\u9fa5';
    }

    /**
     * 判断是否为英文字符
     */
    private boolean isEnglish(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    /**
     * 计算词频（TF）
     */
    public List<TokenTF> calculateTF(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            return new ArrayList<>();
        }

        // 统计词频
        java.util.Map<String, Integer> wordCount = new java.util.HashMap<>();
        for (String token : tokens) {
            wordCount.put(token, wordCount.getOrDefault(token, 0) + 1);
        }

        // 计算TF值（词频/总词数）
        List<TokenTF> tfList = new ArrayList<>();
        double total = tokens.size();
        for (java.util.Map.Entry<String, Integer> entry : wordCount.entrySet()) {
            TokenTF tf = new TokenTF();
            tf.setToken(entry.getKey());
            tf.setTf(entry.getValue() / total);
            tfList.add(tf);
        }

        return tfList;
    }

    /**
     * 词+TF值实体
     */
    public static class TokenTF {
        private String token;
        private double tf;

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }

        public double getTf() { return tf; }
        public void setTf(double tf) { this.tf = tf; }
    }
}
