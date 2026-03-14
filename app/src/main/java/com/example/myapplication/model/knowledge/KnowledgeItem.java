package com.example.myapplication.model.knowledge;

import java.util.List;

/**
 * 知识条目实体（单条问答）
 */
public class KnowledgeItem {
    private String id;
    private String question;      // 标准问题
    private String answer;        // 参考答案
    private List<String> keywords; // 关键词

    // TF-IDF计算临时字段
    private double similarityScore; // 相似度得分
    private double[] vector;        // 向量表示

    public KnowledgeItem() {}

    public KnowledgeItem(String id, String question, String answer, List<String> keywords) {
        this.id = id;
        this.question = question;
        this.answer = answer;
        this.keywords = keywords;
    }

    // Getter & Setter
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }

    public List<String> getKeywords() { return keywords; }
    public void setKeywords(List<String> keywords) { this.keywords = keywords; }

    public double getSimilarityScore() { return similarityScore; }
    public void setSimilarityScore(double similarityScore) { this.similarityScore = similarityScore; }

    public double[] getVector() { return vector; }
    public void setVector(double[] vector) { this.vector = vector; }

    // 获取用于检索的文本（问题+答案）
    public String getSearchableText() {
        return question + " " + answer;
    }
}
