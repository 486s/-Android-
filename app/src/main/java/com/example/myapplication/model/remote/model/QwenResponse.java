package com.example.myapplication.model.remote.model;

import java.util.List;

public class QwenResponse {
    private List<Choice> choices;

    public List<Choice> getChoices() {
        return choices;
    }

    public static class Choice {
        private QwenMessage message;

        public QwenMessage getMessage() {
            return message;
        }
    }
}
