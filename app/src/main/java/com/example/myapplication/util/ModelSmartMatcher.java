// com/example/myapplication/viewModel/ModelSmartMatcher.java
package com.example.myapplication.util;

import android.content.Context;
import android.content.res.AssetManager;
import android.text.TextUtils;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 智能模型匹配器：适配现有ChatViewModel的模型类型（0=心理/1=日常/2=疾病）
 */
public class ModelSmartMatcher {
    // 模型类型与原有索引完全对齐
    private static final String TAG = "ModelSmartMatcher";
    private static final String KEYWORDS_ASSET_PATH = "model_keywords.json";

    public enum ModelType {
        PSYCHOLOGICAL(0, "心理顾问"),
        DAILY(1, "日常顾问"),
        MEDICAL(2, "疾病顾问");

        private final int index;
        private final String name;

        ModelType(int index, String name) {
            this.index = index;
            this.name = name;
        }

        public int getIndex() {
            return index;
        }

        public String getName() {
            return name;
        }

        // 根据索引获取枚举
        public static ModelType fromIndex(int index) {
            for (ModelType type : values()) {
                if (type.index == index) {
                    return type;
                }
            }
            return DAILY; // 默认日常顾问
        }
    }

    // 关键词配置实体
    private static class KeywordConfig {
        List<String> exactKeywords; // 精确匹配关键词
        List<String> regexPatterns; // 正则匹配规则
        int weight; // 匹配权重（越高优先级越高）
    }

    // 全局关键词配置（内存缓存）
    private static Map<ModelType, KeywordConfig> keywordConfigMap;
    // 用户手动锁定的模型（记忆用户选择）
    private static ModelType userLockedModel;

    /**
     * 初始化关键词库（建议在Application中调用）
     */
    public static void init(Context context) {
        if (keywordConfigMap != null) return;
        keywordConfigMap = new HashMap<>();
        loadKeywordsFromAssets(context);
    }

    /**
     * 从Assets加载动态关键词库
     */
    private static void loadKeywordsFromAssets(Context context) {
        AssetManager assetManager = context.getAssets();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(assetManager.open(KEYWORDS_ASSET_PATH), "UTF-8"))) {

            // 解析JSON配置
            Type type = new TypeToken<Map<String, KeywordConfig>>() {}.getType();
            Map<String, KeywordConfig> rawConfig = new Gson().fromJson(reader, type);

            // 映射到ModelType
            keywordConfigMap.put(ModelType.PSYCHOLOGICAL, rawConfig.get("psychological"));
            keywordConfigMap.put(ModelType.MEDICAL, rawConfig.get("medical"));
            keywordConfigMap.put(ModelType.DAILY, rawConfig.get("daily"));

        } catch (IOException e) {
            Log.e(TAG, "加载关键词库失败", e);
            // 加载失败时使用默认关键词库
            initDefaultKeywords();
        }
    }

    /**
     * 默认关键词库（兜底方案）
     */
    private static void initDefaultKeywords() {
        // 心理顾问配置
        KeywordConfig psychoConfig = new KeywordConfig();
        psychoConfig.exactKeywords = new ArrayList<String>() {{
            add("焦虑"); add("抑郁"); add("失眠"); add("压力"); add("情绪");
            add("心理"); add("烦躁"); add("孤独"); add("自卑"); add("恐惧");
            add("强迫症"); add("社交恐惧"); add("产后抑郁"); add("心理咨询");
        }};
        psychoConfig.regexPatterns = new ArrayList<String>() {{
            add("睡不着.*"); add("心情.*不好"); add("感觉.*压抑");
        }};
        psychoConfig.weight = 3;

        // 疾病顾问配置
        KeywordConfig medicalConfig = new KeywordConfig();
        medicalConfig.exactKeywords = new ArrayList<String>() {{
            add("感冒"); add("发烧"); add("咳嗽"); add("头痛"); add("胃痛");
            add("腹泻"); add("高血压"); add("糖尿病"); add("用药"); add("症状");
            add("疾病"); add("医院"); add("医生"); add("检查"); add("治疗");
        }};
        medicalConfig.regexPatterns = new ArrayList<String>() {{
            add(".*疼.*"); add(".*不舒服.*"); add("吃什么药.*");
        }};
        medicalConfig.weight = 2;

        // 日常顾问配置
        KeywordConfig dailyConfig = new KeywordConfig();
        dailyConfig.exactKeywords = new ArrayList<String>() {{
            add("天气"); add("旅游"); add("购物"); add("学习"); add("工作");
        }};
        dailyConfig.regexPatterns = new ArrayList<>();
        dailyConfig.weight = 1;

        // 存入配置表
        keywordConfigMap.put(ModelType.PSYCHOLOGICAL, psychoConfig);
        keywordConfigMap.put(ModelType.MEDICAL, medicalConfig);
        keywordConfigMap.put(ModelType.DAILY, dailyConfig);
    }

    /**
     * 智能匹配模型（核心方法：适配动态关键词配置）
     * @param inputText 用户输入内容
     * @return 匹配的模型索引（0/1/2）
     */
    public static int matchModelIndex(String inputText) {
        // 1. 如果用户手动锁定模型，返回锁定的索引
        if (userLockedModel != null) {
            return userLockedModel.getIndex();
        }

        // 2. 空输入返回默认日常顾问
        if (TextUtils.isEmpty(inputText)) {
            return ModelType.DAILY.getIndex();
        }

        // 3. 初始化关键词配置（防止未初始化）
        if (keywordConfigMap == null) {
            initDefaultKeywords();
        }

        String text = inputText.toLowerCase().trim();
        Map<ModelType, Integer> scoreMap = new HashMap<>();
        scoreMap.put(ModelType.PSYCHOLOGICAL, 0);
        scoreMap.put(ModelType.MEDICAL, 0);
        scoreMap.put(ModelType.DAILY, 0);

        // 4. 多维度计分（精确匹配+正则匹配+权重）
        for (Map.Entry<ModelType, KeywordConfig> entry : keywordConfigMap.entrySet()) {
            ModelType type = entry.getKey();
            KeywordConfig config = entry.getValue();
            int score = 0;

            // 4.1 精确关键词匹配（每个关键词计1分）
            if (config.exactKeywords != null) {
                for (String keyword : config.exactKeywords) {
                    if (text.contains(keyword.toLowerCase())) {
                        score += 1;
                    }
                }
            }

            // 4.2 正则匹配（每个规则计2分）
            if (config.regexPatterns != null) {
                for (String regex : config.regexPatterns) {
                    if (Pattern.matches(regex.toLowerCase(), text)) {
                        score += 2;
                    }
                }
            }

            // 4.3 乘以权重（提升高优先级模型的得分）
            scoreMap.put(type, score * config.weight);
        }

        // 5. 选择得分最高的模型
        ModelType bestMatch = ModelType.DAILY;
        int maxScore = 0;
        for (Map.Entry<ModelType, Integer> entry : scoreMap.entrySet()) {
            if (entry.getValue() > maxScore) {
                maxScore = entry.getValue();
                bestMatch = entry.getKey();
            }
        }

        return bestMatch.getIndex();
    }

    /**
     * 手动锁定模型（用户手动切换时调用）
     * @param modelIndex 模型索引
     */
    public static void lockModel(int modelIndex) {
        userLockedModel = ModelType.fromIndex(modelIndex);
    }

    /**
     * 解锁模型（恢复自动切换）
     */
    public static void unlockModel() {
        userLockedModel = null;
    }

    /**
     * 获取当前锁定的模型索引
     */
    public static int getLockedModelIndex() {
        return userLockedModel != null ? userLockedModel.getIndex() : -1;
    }
}
