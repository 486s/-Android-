package com.example.myapplication.model.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "user")
public class UserEntity {
    @PrimaryKey
    @NonNull
    private String account; // 账号作为主键
    private String password; // 加密后的密码
    private long loginTime; // 最后登录时间
    private boolean isAutoLogin; // 是否开启自动登录
    // ========== 新增：用户名字段 ==========
    private String username;

    public UserEntity(@NonNull String account, String password) {
        this.account = account;
        this.password = password;
    }

    // 原有 getter/setter 保留
    @NonNull
    public String getAccount() {
        return account;
    }

    public void setAccount(@NonNull String account) {
        this.account = account;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public long getLoginTime() {
        return loginTime;
    }

    public void setLoginTime(long loginTime) {
        this.loginTime = loginTime;
    }

    public boolean isAutoLogin() {
        return isAutoLogin;
    }

    public void setAutoLogin(boolean autoLogin) {
        isAutoLogin = autoLogin;
    }

    // ========== 新增：username 的 getter/setter ==========
    public String getUsername() {
        // 兜底：如果用户名为空，显示账号
        return username == null || username.isEmpty() ? account : username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
