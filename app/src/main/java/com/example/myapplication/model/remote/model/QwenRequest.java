package com.example.myapplication.model.remote.model;

import java.util.List;

public class QwenRequest {
    private String model = "deepseek-chat";
    private List<QwenMessage> messages;
    private float temperature;

    public void setModel(String model) {
        this.model = model;
    }

    public void setMessages(List<QwenMessage> messages) {
        this.messages = messages;
    }

    public void setTemperature(float temperature) {
        this.temperature = temperature;
    }
}
