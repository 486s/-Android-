package com.example.myapplication.viewModel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.myapplication.model.common.Result;
import com.example.myapplication.model.local.entity.UserEntity;
import com.example.myapplication.model.repository.UserRepository;
import com.example.myapplication.util.EncryptUtil;

public class LoginViewModel extends AndroidViewModel {
    private final UserRepository userRepository;
    private final MutableLiveData<Result<UserEntity>> loginResult = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application application) {
        super(application);
        userRepository = new UserRepository(application);
    }

    // 登录方法
    public void login(String account, String password, boolean autoLogin) {
        String encryptPwd = EncryptUtil.sha256Encrypt(password);
        new Thread(() -> {
            // 先尝试登录
            UserEntity user = userRepository.login(account, encryptPwd);
            if (user == null) {
                // 如果用户不存在，尝试查找是否账号已存在但密码错误
                if (userRepository.getUser(account) == null) {
                    // 账号不存在，自动注册
                    user = new UserEntity(account, encryptPwd);
                    user.setAutoLogin(autoLogin);
                    user.setLoginTime(System.currentTimeMillis());
                    userRepository.insertUser(user);
                    loginResult.postValue(new Result.Success<>(user));
                } else {
                    // 账号存在但密码错误
                    loginResult.postValue(new Result.Error<>(new Exception("密码错误")));
                }
            } else {
                // 登录成功，更新状态
                user.setAutoLogin(autoLogin);
                user.setLoginTime(System.currentTimeMillis());
                userRepository.updateUser(user);
                loginResult.postValue(new Result.Success<>(user));
            }
        }).start();
    }

    public LiveData<Result<UserEntity>> getLoginResult() {
        return loginResult;
    }
}
