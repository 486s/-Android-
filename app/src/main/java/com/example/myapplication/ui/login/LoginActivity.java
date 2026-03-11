package com.example.myapplication.ui.login;

import android.content.Intent;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;
import androidx.lifecycle.ViewModelProvider;
import com.example.myapplication.R;
import com.example.myapplication.base.BaseActivity;
import com.example.myapplication.base.BaseApplication;
import com.example.myapplication.model.local.entity.UserEntity;
import com.example.myapplication.ui.chat.ChatActivity;
import com.example.myapplication.viewModel.LoginViewModel;
import com.example.myapplication.model.common.Result;

public class LoginActivity extends BaseActivity {

    private LoginViewModel viewModel;
    private EditText etAccount;
    private EditText etPassword;
    private CheckBox cbAutoLogin;
    private Button btnLogin;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_login;
    }

    @Override
    protected void initView() {
        etAccount = findViewById(R.id.et_account);
        etPassword = findViewById(R.id.et_password);
        cbAutoLogin = findViewById(R.id.cb_auto_login);
        btnLogin = findViewById(R.id.btn_login);
    }

    @Override
    protected void initData() {
        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        // 观察登录结果（增加空指针防护）
        viewModel.getLoginResult().observe(this, result -> {
            if (result == null) return;

            if (result instanceof Result.Success) {
                UserEntity user = ((Result.Success<UserEntity>) result).getData();
                if (user != null) {
                    Toast.makeText(this, "登录成功", Toast.LENGTH_SHORT).show();

                    // 更新全局状态
                    BaseApplication.getInstance().setLogin(true);
                    BaseApplication.getInstance().setCurrentUser(user);

                    // 跳转主页
                    startActivity(new Intent(this, ChatActivity.class));
                    finish();
                }
            } else if (result instanceof Result.Error) {
                Exception error = ((Result.Error<UserEntity>) result).getError();
                String errorMsg = error != null ? error.getMessage() : "登录失败";
                Toast.makeText(this, errorMsg, Toast.LENGTH_SHORT).show();
            }
        });

        // 检查自动登录状态
        if (BaseApplication.getInstance().isLogin()) {
            startActivity(new Intent(this, ChatActivity.class));
            finish();
        }
    }

    @Override
    protected void initEvent() {
        btnLogin.setOnClickListener(v -> {
            String account = etAccount.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            boolean autoLogin = cbAutoLogin.isChecked();

            if (TextUtils.isEmpty(account) || TextUtils.isEmpty(password)) {
                Toast.makeText(this, "账号密码不能为空", Toast.LENGTH_SHORT).show();
                return;
            }

            // 调用ViewModel的登录方法
            viewModel.login(account, password, autoLogin);
        });
    }
}
