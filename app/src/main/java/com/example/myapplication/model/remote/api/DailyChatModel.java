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

public class DailyChatModel implements ChatModel {
    private OkHttpClient client;
    private Call currentCall;

    public DailyChatModel() {
        client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    @Override
    public void sendMessage(String content, List<ChatMessage> history, Callback<String> callback) {
        // 构建请求参数（封装历史上下文）
        QwenRequest request = buildRequest(content, history);
        MediaType mediaType = MediaType.parse("application/json; charset=utf-8");
        RequestBody body = RequestBody.create(mediaType, new Gson().toJson(request));
        Request okRequest = new Request.Builder()
                .url("https://api.deepseek.com/v1/chat/completions") // 修正为通义千问真实 API 地址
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
                        // 简单的空安全检查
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
        return "通义千问（日常顾问）";
    }

    @Override
    public int getModelType() {
        return 1;
    }

    // 构建请求参数（封装历史上下文）
    private QwenRequest buildRequest(String content, List<ChatMessage> history) {
        QwenRequest request = new QwenRequest();
        List<QwenMessage> messages = new ArrayList<>();
        // 添加历史消息
        if (history != null) {
            for (ChatMessage msg : history) {
                QwenMessage qwenMsg = new QwenMessage();
                qwenMsg.setRole(msg.getType() == ChatMessage.TYPE_USER ? "user" : "assistant");
                qwenMsg.setContent(msg.getContent());
                messages.add(qwenMsg);
            }
        }
        // 添加当前消息
        QwenMessage currentMsg = new QwenMessage();
        currentMsg.setRole("user");
        currentMsg.setContent(content);
        messages.add(currentMsg);
        request.setMessages(messages);
        request.setTemperature(0.7f);
        return request;
    }
}
