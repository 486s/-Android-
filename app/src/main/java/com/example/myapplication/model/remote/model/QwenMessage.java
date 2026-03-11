package com.example.myapplication.model.remote.model;

public class QwenMessage {
    private String role;
    private String content;

    public void setRole(String role) {
        this.role = role;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getContent() {
        return content;
    }
}
