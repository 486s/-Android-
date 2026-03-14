package com.example.myapplication.base;

import android.app.Application;
import android.content.Context;

import com.example.myapplication.model.factory.ChatModelFactory;
import com.example.myapplication.model.local.entity.UserEntity;
import com.example.myapplication.model.repository.UserRepository;
import com.example.myapplication.util.ModelSmartMatcher;
import com.example.myapplication.util.RAGConfigUtil;
import com.example.myapplication.util.knowledge.KnowledgeLoader;
import com.example.myapplication.util.knowledge.KnowledgeSearcher;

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

        // 1. 初始化RAG配置工具
        RAGConfigUtil.init(this);

        // 2. 初始化智能匹配器
        ModelSmartMatcher.init(this);

        // 3. 初始化模型工厂（并设置初始开关状态）
        ChatModelFactory.init(this);
        ChatModelFactory.setEnableRAG(RAGConfigUtil.isRAGEnable());

        // ========== 新增：预加载知识库（避免首次发送消息时阻塞）==========
        if (RAGConfigUtil.isRAGEnable()) {
            new Thread(() -> {
                KnowledgeLoader.loadAll(BaseApplication.this);
                KnowledgeSearcher.init();
            }).start();
        }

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

