package com.example.myapplication.base;

import android.app.Application;
import android.content.Context;
import com.example.myapplication.model.local.entity.UserEntity;
import com.example.myapplication.model.repository.UserRepository;

public class BaseApplication extends Application {
    private static BaseApplication instance;
    private boolean isLogin;
    private UserEntity currentUser;
    // 新增：锁对象，保证登录状态初始化完成
    private final Object loginLock = new Object();
    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        // 初始化需要在子线程，避免阻塞主线程，这里简化处理，实际应在启动页处理
        new Thread(this::initLoginState).start();
    }

    private void initLoginState() {
        synchronized (loginLock) { // 加锁保证初始化完成
            UserRepository repository = new UserRepository(this);
            currentUser = repository.getLastLoginUser();
            if (currentUser != null && currentUser.isAutoLogin()) {
                isLogin = true;
            }
            // 唤醒等待的线程
            loginLock.notifyAll();
        }
    }

    public boolean isLoginSync() {
        synchronized (loginLock) {
            // 如果还在初始化，等待最多1秒（避免无限等待）
            try {
                if (currentUser == null) {
                    loginLock.wait(1000);
                }
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            return isLogin;
        }
    }
    public static BaseApplication getInstance() {
        return instance;
    }

    public boolean isLogin() {
        return isLogin;
    }

    public UserEntity getCurrentUser() {
        return currentUser;
    }

    public void setLogin(boolean login) {
        isLogin = login;
    }

    public void setCurrentUser(UserEntity user) {
        this.currentUser = user;
    }
}
