package com.example.myapplication.model.remote.api;

import androidx.annotation.NonNull;
import com.example.myapplication.model.local.entity.ChatMessage;
import com.example.myapplication.model.remote.model.QwenMessage;
import com.example.myapplication.model.remote.model.QwenRequest;
import com.example.myapplication.model.remote.model.QwenResponse;
import com.example.myapplication.util.Constants;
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

public class MedicalChatModel implements ChatModel {
    private OkHttpClient client;
    private Call currentCall;

    public MedicalChatModel() {
        client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    @Override
    public void sendMessage(String content, List<ChatMessage> history, Callback<String> callback) {
        QwenRequest request = buildRequest(content, history);
        MediaType mediaType = MediaType.parse("application/json; charset=utf-8");
        RequestBody body = RequestBody.create(mediaType, new Gson().toJson(request));
        Request okRequest = new Request.Builder()
                .url("https://api.deepseek.com/v1/chat/completions")
                .post(body)
                .addHeader("Authorization", "Bearer " + Constants.deepseek_API_KEY)
                .addHeader("Content-Type", "application/json")
                .build();
        currentCall = client.newCall(okRequest);
        currentCall.enqueue(new okhttp3.Callback() {
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    String responseStr = response.body().string();
                    try {
                        QwenResponse qwenResponse = new Gson().fromJson(responseStr, QwenResponse.class);
                        if (qwenResponse != null && qwenResponse.getChoices() != null && !qwenResponse.getChoices().isEmpty()) {
                            String reply = qwenResponse.getChoices().get(0).getMessage().getContent();
                            callback.onSuccess(reply);
                        } else {
                             callback.onError(new Exception("API返回数据格式异常"));
                        }
                    } catch (Exception e) {
                        callback.onError(new Exception("解析失败: " + e.getMessage()));
                    }
                } else {
                    callback.onError(new Exception("请求失败，状态码：" + response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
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
        return "专业医疗模型（疾病顾问）";
    }

    @Override
    public int getModelType() {
        return 2;
    }

    private QwenRequest buildRequest(String content, List<ChatMessage> history) {
        QwenRequest request = new QwenRequest();
        List<QwenMessage> messages = new ArrayList<>();
        
        // 添加系统预设
        QwenMessage systemMsg = new QwenMessage();
        systemMsg.setRole("system");
        systemMsg.setContent("你是一个专业的医疗顾问，请提供准确、客观的医疗建议。注意：你的建议仅供参考，不作为最终诊断依据。");
        messages.add(systemMsg);

        if (history != null) {
            for (ChatMessage msg : history) {
                QwenMessage qwenMsg = new QwenMessage();
                qwenMsg.setRole(msg.getType() == ChatMessage.TYPE_USER ? "user" : "assistant");
                qwenMsg.setContent(msg.getContent());
                messages.add(qwenMsg);
            }
        }
        QwenMessage currentMsg = new QwenMessage();
        currentMsg.setRole("user");
        currentMsg.setContent(content);
        messages.add(currentMsg);
        
        request.setMessages(messages);
        return request;
    }
}
