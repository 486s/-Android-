package com.example.myapplication.ui.chat;

import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.view.GravityCompat;
import androidx.appcompat.app.AlertDialog;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.base.BaseActivity;
import com.example.myapplication.base.BaseApplication;
import com.example.myapplication.model.common.Result;
import com.example.myapplication.model.local.entity.ChatMessage;
import com.example.myapplication.model.local.entity.UserEntity;
import com.example.myapplication.model.repository.UserRepository;
import com.example.myapplication.ui.login.LoginActivity;
import com.example.myapplication.viewModel.ChatViewModel;

import java.util.ArrayList;

public class ChatActivity extends BaseActivity {

    private ChatViewModel viewModel;
    private ChatAdapter chatAdapter;
    private ProgressDialog loadingDialog;

    // 核心基础控件声明
    private DrawerLayout drawerLayout; // 抽屉布局核心
    private ImageView ivMenu;          // 顶部菜单按钮
    private EditText etInput;          // 聊天输入框
    private Button btnSend;            // 发送按钮
    private ImageView ivNewChat;       //顶边栏新会话按钮
    // 左侧侧边栏功能项控件声明
    private LinearLayout llNewChat;    // 新对话
    private LinearLayout llCollect;    // 我的收藏
    private LinearLayout llHistory;    // 历史记录
    private LinearLayout llFunction;   // 功能中心

    // 聊天区 RecyclerView
    private RecyclerView rvChat;

    // 新增：输入法管理器（用于弹/隐藏键盘）
    private InputMethodManager imm;
    // 新增：退出登录控件
    private LinearLayout llLogout;
    // 新增：用户名显示控件
    private TextView tvUsername;
    // ========== 修正1：将historyLauncher移到类成员变量区域 ==========
    private ActivityResultLauncher<Intent> historyLauncher;

    @Override
    protected int getLayoutId() {
        // 只保留返回布局ID的逻辑，移除后面的所有代码
        return R.layout.activity_main;
    }

    @Override
    protected void initView() {

        if (!BaseApplication.getInstance().isLogin()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish(); // 关闭ChatActivity，防止返回键回到未登录的聊天页
            return;
        }

        // 🔥 替换废弃API：兼容新旧版本的状态栏透明适配
        initStatusBarTransparent();

        // 初始化加载对话框
        loadingDialog = new ProgressDialog(this);
        loadingDialog.setMessage("正在思考中...");
        loadingDialog.setCancelable(false);
        llLogout = findViewById(R.id.ll_logout);
        tvUsername = findViewById(R.id.tv_username);
        drawerLayout = findViewById(R.id.drawer_layout);
        ivMenu = findViewById(R.id.iv_menu);
        ivNewChat = findViewById(R.id.iv_new_chat); // 初始化顶边栏新会话按钮
        etInput = findViewById(R.id.et_input);
        btnSend = findViewById(R.id.btn_send);
        rvChat = findViewById(R.id.rv_chat);

        // 新增：初始化输入法管理器
        imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);

        // 侧边栏
        llNewChat = findViewById(R.id.ll_new_chat);
        llCollect = findViewById(R.id.ll_collect);
        llHistory = findViewById(R.id.ll_history);
        llFunction = findViewById(R.id.ll_function);

        // 初始化RecyclerView
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        chatAdapter = new ChatAdapter(new ArrayList<>());
        rvChat.setAdapter(chatAdapter);

        // ========== 核心修改1：点击输入框弹键盘 ==========
        etInput.setOnClickListener(v -> {
            etInput.requestFocus(); // 获取焦点
            // 延迟弹键盘（避免布局未渲染完成）
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (imm != null) {
                    imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
                }
            }, 100);
        });

        // 补充：聚焦时也弹键盘（防止焦点丢失后重新聚焦不弹）
        etInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && imm != null) {
                imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
            }
        });

        // ========== 修正2：初始化historyLauncher（必须在initView中） ==========
        historyLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    // 处理从HistoryActivity返回的结果
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        String sessionId = result.getData().getStringExtra("sessionId");
                        if (sessionId != null) {
                            // 切换到选中的历史会话
                            viewModel.switchToSession(sessionId);
                            Toast.makeText(this, "已加载历史对话", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );

        // ========== 核心修改2：修复标题显示不全（状态栏适配优化） ==========
        // 给根布局添加状态栏高度的内边距，避免标题被遮挡
        View rootView = findViewById(android.R.id.content);
        rootView.setPadding(0, getStatusBarHeight(), 0, 0);
        // 给聊天列表添加顶部内边距，首条消息不被导航栏遮挡
        rvChat.setPadding(rvChat.getPaddingLeft(),
                dp2px(20),
                rvChat.getPaddingRight(),
                rvChat.getPaddingBottom());

        UserEntity currentUser = BaseApplication.getInstance().getCurrentUser();
        if (currentUser != null && !TextUtils.isEmpty(currentUser.getUsername())) {
            tvUsername.setText(currentUser.getUsername());
        } else {
            tvUsername.setText("默认账号"); // 兜底显示
        }
    }

    @Override
    protected void initData() {
        // 初始化ViewModel
        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);

        // ========== 迁移过来的错误监听代码 ==========
        // 观察错误信息（从getLayoutId迁移到这里）
        viewModel.errorMsg.observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        });

        // 观察加载状态（可选：显示进度条）（从getLayoutId迁移到这里）
        viewModel.isLoading.observe(this, isLoading -> {
            // 这里可以控制加载动画显示/隐藏
            // 简单实现：改变发送按钮状态
            btnSend.setEnabled(!isLoading);
            btnSend.setText(isLoading ? "..." : "发送");
        });
        // ==========================================

        // 观察消息列表数据 (用于历史记录或全量刷新)
        viewModel.messageList.observe(this, messages -> {
            chatAdapter.setMessages(messages);
            if (!messages.isEmpty()) {
                rvChat.scrollToPosition(messages.size() - 1);
            }

            // 重新设置点击监听器
            chatAdapter.setOnItemClickListener((message, position) -> {
                showLongClickDialog(message);
            });
        });

        // 观察加载状态
        viewModel.getLoadingState().observe(this, isLoading -> {
            if (isLoading) {
                loadingDialog.show();
            } else {
                loadingDialog.dismiss();
            }
        });

        // 观察消息结果 (用于增量更新和错误处理)
        viewModel.getMessageResult().observe(this, result -> {
            if (result instanceof Result.Success) {
                ChatMessage message = ((Result.Success<ChatMessage>) result).getData();
                chatAdapter.addMessage(message);
                // 自动滚动到底部
                rvChat.scrollToPosition(chatAdapter.getItemCount() - 1);
            } else {
                Exception e = ((Result.Error<?>) result).getError();
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void initEvent() {
        // 顶部菜单按钮点击
        ivMenu.setOnClickListener(v -> {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawers();
            } else {
                drawerLayout.openDrawer(GravityCompat.START);
            }
        });

        ivNewChat.setOnClickListener(v -> {
            // 1. 清空当前聊天列表（和侧边栏新会话逻辑一致）
            chatAdapter.setMessages(new ArrayList<>());
            // 2. 调用ViewModel清空历史（复用原有逻辑）
            viewModel.clearHistory();
            // 3. 聚焦输入框并弹键盘
            etInput.requestFocus();
            if (imm != null) {
                imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
            }
            // 4. 提示用户
            Toast.makeText(this, "已创建新对话", Toast.LENGTH_SHORT).show();
        });

        // 发送按钮点击
        btnSend.setOnClickListener(v -> sendMessage());

        // 输入框回车发送
        etInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });

        initLeftSidebarClick();
    }

    // 可选：删除旧版onActivityResult（已用新API替代，保留也不影响）
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            String sessionId = data.getStringExtra("sessionId");
            if (sessionId != null) {
                viewModel.switchToSession(sessionId);
                Toast.makeText(this, "已加载历史对话", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showLongClickDialog(ChatMessage message) {
        String[] options = {message.isCollected() ? "取消收藏" : "收藏消息", "删除消息"};
        new AlertDialog.Builder(this)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        viewModel.toggleCollect(message);
                        Toast.makeText(this, message.isCollected() ? "已收藏" : "已取消收藏", Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        viewModel.deleteMessage(message);
                        Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void showModelSelectionDialog() {
        String[] models = {"心理顾问", "日常顾问 (通义千问)", "疾病顾问"};
        new AlertDialog.Builder(this)
                .setTitle("切换模型")
                .setItems(models, (dialog, which) -> {
                    viewModel.setModelType(which);
                    Toast.makeText(this, "已切换为：" + models[which], Toast.LENGTH_SHORT).show();
                    // 刷新侧边栏或其他UI状态
                    drawerLayout.closeDrawers();
                })
                .show();
    }

    private void sendMessage() {
        String content = etInput.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(this, "请输入消息内容", Toast.LENGTH_SHORT).show();
            return;
        }

        // 新增：发送消息后隐藏键盘
        if (imm != null) {
            imm.hideSoftInputFromWindow(etInput.getWindowToken(), 0);
        }

        // 委托给ViewModel处理业务逻辑
        viewModel.sendMessage(content);

        // View层只负责UI状态重置
        etInput.setText("");
    }

    private void initLeftSidebarClick() {
        llNewChat.setOnClickListener(v -> {
            viewModel.clearHistory();
            drawerLayout.closeDrawers();
            etInput.requestFocus();
            // 新增：新对话时自动弹键盘
            if (imm != null) {
                imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
            }
            Toast.makeText(this, "已创建新对话", Toast.LENGTH_SHORT).show();
        });

        llCollect.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            Toast.makeText(this, "我的收藏功能开发中...", Toast.LENGTH_SHORT).show();
        });

        llHistory.setOnClickListener(v -> {
            // 1. 关闭侧边栏
            drawerLayout.closeDrawers();
            // 2. 直接跳转到 HistoryActivity（删除旧的 Toast 提示）
            Intent intent = new Intent(ChatActivity.this, HistoryActivity.class);
            // 用新的 Activity Result API 启动（已初始化）
            historyLauncher.launch(intent);
            // 注释旧版API（可选）
            // startActivityForResult(intent, 100);
        });

        // 功能中心 - 切换模型
        llFunction.setOnClickListener(v -> {
            showModelSelectionDialog();
        });

        // ========== 新增：退出登录 ==========
        LinearLayout llLogout = findViewById(R.id.ll_logout);
        llLogout.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            // 弹出确认对话框
            new AlertDialog.Builder(this)
                    .setTitle("退出登录")
                    .setMessage("确定要退出当前账号吗？")
                    .setPositiveButton("确定", (dialog, which) -> {
                        // 清除全局登录状态
                        BaseApplication.getInstance().setLogin(false);
                        BaseApplication.getInstance().setCurrentUser(null);
                        // 清除本地存储的用户信息（根据UserRepository实现）
                        new UserRepository(this).clearLoginUser();
                        // 跳转到登录页
                        startActivity(new Intent(this, LoginActivity.class));
                        finish();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });
    }

    private void initStatusBarTransparent() {
        Window window = getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController insetsController = window.getInsetsController();
            if (insetsController != null) {
                insetsController.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                insetsController.hide(android.view.WindowInsets.Type.statusBars());
            }
        } else {
            int systemUiFlags = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                systemUiFlags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            window.getDecorView().setSystemUiVisibility(systemUiFlags);
        }
    }

    // ========== 新增工具方法：解决标题/消息显示不全 ==========
    /**
     * 获取状态栏高度
     */
    private int getStatusBarHeight() {
        int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            return getResources().getDimensionPixelSize(resourceId);
        }
        return dp2px(24); // 兜底默认值
    }

    /**
     * dp转px
     */
    private int dp2px(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }
}
