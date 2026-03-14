package com.example.myapplication.model.remote.api;

import android.content.Context;
import android.text.TextUtils;
import android.util.Log;

import com.example.myapplication.model.local.entity.ChatMessage;
import com.example.myapplication.model.knowledge.KnowledgeItem;
import com.example.myapplication.model.remote.model.QwenMessage;
import com.example.myapplication.model.remote.model.QwenRequest;
import com.example.myapplication.model.remote.model.QwenResponse;
import com.example.myapplication.util.Constants;
import com.example.myapplication.util.ModelSmartMatcher;
import com.example.myapplication.util.knowledge.KnowledgeLoader;
import com.example.myapplication.util.knowledge.KnowledgeSearcher;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * RAG增强聊天模型（TF-IDF检索+DeepSeek API）
 */
public class TFIDFRAGChatModel implements ChatModel {
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private OkHttpClient client;
    private Call currentCall;
    private Context appContext;

    public TFIDFRAGChatModel(Context context) {
        this.appContext = context.getApplicationContext();
        this.client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();

        // 确保 KnowledgeSearcher 已初始化（BaseApplication 已加载知识库）
        new Thread(() -> {
            KnowledgeSearcher.init();
        }).start();

    }

    @Override
    public void sendMessage(String content, List<ChatMessage> history, Callback<String> callback) {
        Log.d("TFIDF-RAG", "sendMessage 被调用, 内容: " + content);

        if (TextUtils.isEmpty(content)) {
            callback.onError(new Exception("输入内容为空"));
            return;
        }

        try {
            // 1. 智能匹配模型类型
            int modelType = ModelSmartMatcher.matchModelIndex(content);
            Log.d("TFIDF-RAG", "匹配模型类型: " + modelType);

            String category = KnowledgeLoader.getCategoryByModelType(modelType);
            Log.d("TFIDF-RAG", "知识库分类: " + category);

            // 2. 检索相似知识
            Log.d("TFIDF-RAG", "开始检索知识...");
            List<KnowledgeItem> relevantDocs = KnowledgeSearcher.search(content, category);
            Log.d("TFIDF-RAG", "检索完成, 结果数: " + (relevantDocs != null ? relevantDocs.size() : 0));

            // 3. 构建增强Prompt
            String prompt = buildPrompt(content, relevantDocs, modelType);

            // 4. 调用DeepSeek API（复用原有逻辑）
            callDeepSeekAPI(prompt, history, callback);

        } catch (Exception e) {
            callback.onError(e);
        }
    }

    /**
     * 构建RAG增强Prompt
     */
    private String buildPrompt(String query, List<KnowledgeItem> docs, int modelType) {
        StringBuilder sb = new StringBuilder();

        // 系统角色提示
        sb.append(getSystemPrompt(modelType)).append("\n\n");

        // 追加知识库内容（如有）
        if (docs != null && !docs.isEmpty()) {
            sb.append("【参考知识】\n");
            for (int i = 0; i < docs.size(); i++) {
                KnowledgeItem doc = docs.get(i);
                sb.append(String.format("知识%d（相似度：%.2f）：\n", i+1, doc.getSimilarityScore()));
                sb.append(doc.getAnswer()).append("\n\n");
            }
            sb.append("【回答要求】：优先参考以上知识回答，保持准确、简洁。\n\n");
        }

        // 用户问题
        sb.append("【用户问题】：").append(query);

        return sb.toString();
    }

    /**
     * 获取模型专属系统提示
     */
    private String getSystemPrompt(int modelType) {
        switch (modelType) {
            case 0: // 心理顾问
                return "你是专业心理咨询师，回答要温暖、专业、有同理心，帮助用户缓解心理问题。";
            case 1: // 日常顾问
                return "你是全能日常顾问，回答要实用、易懂、亲切，解决生活/工作/学习问题。";
            case 2: // 疾病顾问
                return "你是专业健康顾问，回答要严谨、科学，提示用户必要时及时就医。";
            default:
                return "你是智能助手，回答要准确、简洁、有用。";
        }
    }

    /**
     * 调用DeepSeek API（复用原有逻辑）
     */
    private void callDeepSeekAPI(String prompt, List<ChatMessage> history, Callback<String> callback) {
        // 构建请求参数
        QwenRequest request = new QwenRequest();
        List<QwenMessage> messages = new ArrayList<>();

        // 历史消息
        if (history != null) {
            for (ChatMessage msg : history) {
                QwenMessage qMsg = new QwenMessage();
                qMsg.setRole(msg.getType() == ChatMessage.TYPE_USER ? "user" : "assistant");
                qMsg.setContent(msg.getContent());
                messages.add(qMsg);
            }
        }

        // 当前消息
        QwenMessage currentMsg = new QwenMessage();
        currentMsg.setRole("user");
        currentMsg.setContent(prompt);
        messages.add(currentMsg);

        request.setMessages(messages);
        request.setTemperature(0.7f); // 随机性

        // 发起请求
        RequestBody body = RequestBody.create(JSON, new Gson().toJson(request));
        Request okRequest = new Request.Builder()
                .url("https://api.deepseek.com/v1/chat/completions")
                .post(body)
                .addHeader("Authorization", "Bearer " + Constants.deepseek_API_KEY)
                .addHeader("Content-Type", "application/json")
                .build();

        currentCall = client.newCall(okRequest);
        currentCall.enqueue(new okhttp3.Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    String respStr = response.body().string();
                    try {
                        QwenResponse qResp = new Gson().fromJson(respStr, QwenResponse.class);
                        if (qResp != null && qResp.getChoices() != null && !qResp.getChoices().isEmpty()) {
                            callback.onSuccess(qResp.getChoices().get(0).getMessage().getContent());
                        } else {
                            callback.onError(new Exception("API返回空数据"));
                        }
                    } catch (Exception e) {
                        callback.onError(new Exception("解析失败：" + e.getMessage()));
                    }
                } else {
                    callback.onError(new Exception("请求失败，状态码：" + response.code()));
                }
            }

            @Override
            public void onFailure(Call call, IOException e) {
                if (!call.isCanceled()) {
                    callback.onError(e);
                }
            }
        });
    }

    @Override
    public void cancelRequest() {
        if (currentCall != null && !currentCall.isCanceled()) {
            currentCall.cancel();
        }
    }

    @Override
    public String getModelName() {
        return "RAG智能顾问";
    }

    @Override
    public int getModelType() {
        return 1; // 默认日常顾问类型
    }
}
