package com.example.myapplication.util.tfidf;


/**
 * 余弦相似度计算（衡量两个向量的相似程度）
 */
public class CosineSimilarity {

    /**
     * 计算余弦相似度（结果∈[0,1]，值越大越相似）
     */
    public double calculate(double[] vectorA, double[] vectorB) {
        if (vectorA == null || vectorB == null || vectorA.length != vectorB.length) {
            return 0.0;
        }

        double dotProduct = 0.0; // 点积
        double normA = 0.0;      // 向量A的模
        double normB = 0.0;      // 向量B的模

        for (int i = 0; i < vectorA.length; i++) {
            dotProduct += vectorA[i] * vectorB[i];
            normA += vectorA[i] * vectorA[i];
            normB += vectorB[i] * vectorB[i];
        }

        // 避免除以0
        if (normA == 0 || normB == 0) {
            return 0.0;
        }

        // 余弦相似度公式：cosθ = (A·B) / (|A|×|B|)
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
