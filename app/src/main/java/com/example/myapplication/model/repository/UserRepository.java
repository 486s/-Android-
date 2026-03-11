package com.example.myapplication.model.repository;

import android.content.Context;
import com.example.myapplication.model.local.db.AppDatabase;
import com.example.myapplication.model.local.db.UserDao;
import com.example.myapplication.model.local.entity.UserEntity;

import android.content.Context;

public class UserRepository {
    private final UserDao userDao;

    public UserRepository(Context context) {
        AppDatabase db = AppDatabase.getDatabase(context);
        userDao = db.userDao();
    }

    // 原有方法保留
    public UserEntity login(String account, String password) {
        return userDao.login(account, password);
    }

    public void insertUser(UserEntity user) {
        userDao.insertUser(user);
    }

    public void updateUser(UserEntity user) {
        userDao.updateUser(user);
    }

    public UserEntity getLastLoginUser() {
        return userDao.getLastLoginUser();
    }

    public UserEntity getUser(String account) {
        return userDao.getUser(account);
    }

    // ========== 核心新增：实现 clearLoginUser 方法 ==========
    /**
     * 退出登录：重置自动登录状态（推荐方案，保留用户数据）
     * Room 数据库操作必须在子线程执行，此处用 Thread 保证线程安全
     */
    public void clearLoginUser() {
        new Thread(() -> {
            // 方案1：仅重置自动登录状态（推荐）- 保留用户数据，下次可直接选择账号
            userDao.clearAutoLoginStatus();

            // 方案2：彻底删除所有用户数据（如需启用，注释方案1，取消注释方案2）
            // userDao.deleteAllUsers();
        }).start();
    }
}
