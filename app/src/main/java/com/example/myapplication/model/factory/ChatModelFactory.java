package com.example.myapplication.model.factory;

import com.example.myapplication.model.remote.api.ChatModel;
import com.example.myapplication.model.remote.api.DailyChatModel;
import com.example.myapplication.model.remote.api.MedicalChatModel;
import com.example.myapplication.model.remote.api.PsychologyChatModel;

public class ChatModelFactory {
    public static ChatModel createModel(int modelType) {
        switch (modelType) {
            case 0: // 心理顾问（对接文心一言）
                return new PsychologyChatModel();
            case 1: // 日常顾问（对接通义千问）
                return new DailyChatModel();
            case 2: // 疾病顾问（对接专业医疗模型）
                return new MedicalChatModel();
            default:
                return new DailyChatModel();
        }
    }
}
