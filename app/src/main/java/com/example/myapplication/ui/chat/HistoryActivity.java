package com.example.myapplication.ui.chat;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.myapplication.R;
import com.example.myapplication.model.local.entity.ChatMessage;
import com.example.myapplication.viewModel.ChatViewModel;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {
    private ChatViewModel viewModel;
    private HistoryAdapter historyAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // ========== 核心修复：绑定返回按钮点击事件 ==========
        // 找到返回按钮（ID为iv_back，必须和布局一致）
        findViewById(R.id.iv_back).setOnClickListener(v -> {
            // 点击返回，关闭当前页面回到ChatActivity
            finish();
        });

        // 初始化ViewModel
        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);
        // 加载所有历史会话
        viewModel.loadAllSessionHistory();

        // 初始化历史列表
        RecyclerView rvHistory = findViewById(R.id.rv_history);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new HistoryAdapter();
        rvHistory.setAdapter(historyAdapter);

        // 观察历史会话数据
        viewModel.sessionHistory.observe(this, chatMessages -> {
            historyAdapter.setData(chatMessages);
            // 点击历史会话，返回ChatActivity并携带sessionId
            historyAdapter.setOnItemClickListener(sessionId -> {
                Intent intent = new Intent();
                intent.putExtra("sessionId", sessionId);
                setResult(RESULT_OK, intent);
                finish();
            });
        });

        // ========== 适配你的ID：tv_clear_all ==========
        findViewById(R.id.tv_clear_all).setOnClickListener(v -> {
            viewModel.clearAllHistory();
            historyAdapter.clearData();
            // 可选：清空后显示空数据提示（若布局中有tv_empty）
            if (findViewById(R.id.tv_empty) != null) {
                findViewById(R.id.tv_empty).setVisibility(View.VISIBLE);
            }
        });
    }
}
