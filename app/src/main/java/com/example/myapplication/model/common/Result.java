package com.example.myapplication.model.common;

public class Result<T> {
    public static final class Success<T> extends Result<T> {
        public T data;
        public Success(T data) { this.data = data; }
        public T getData() { return data; }
    }
    public static final class Error<T> extends Result<T> {
        public Exception error;
        public Error(Exception error) { this.error = error; }
        public Exception getError() { return error; }
    }
}
