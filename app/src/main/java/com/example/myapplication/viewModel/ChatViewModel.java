package com.example.myapplication.viewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.myapplication.base.BaseViewModel;
import com.example.myapplication.model.local.entity.ChatMessage;
import com.example.myapplication.model.remote.api.ChatModel;
import com.example.myapplication.model.factory.ChatModelFactory;
import com.example.myapplication.model.repository.ChatRepository;
import com.example.myapplication.util.ModelSmartMatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ChatViewModel extends BaseViewModel {
    private final ChatRepository repository;
    private final MutableLiveData<List<ChatMessage>> _messageList = new MutableLiveData<>(new ArrayList<>());
    public final LiveData<List<ChatMessage>> messageList = _messageList;

    private final MutableLiveData<Boolean> _isLoading = new MutableLiveData<>(false);
    public final LiveData<Boolean> isLoading = _isLoading;

    private final MutableLiveData<String> _errorMsg = new MutableLiveData<>();
    public final LiveData<String> errorMsg = _errorMsg;

    private final MutableLiveData<com.example.myapplication.model.common.Result<ChatMessage>> _messageResult = new MutableLiveData<>();
    public final LiveData<com.example.myapplication.model.common.Result<ChatMessage>> messageResult = _messageResult;

    private ChatModel currentChatModel;
    private int currentModelType = 1; // 默认为日常顾问

    // ========== 新增：自动切换相关 ==========
    private boolean autoSwitchEnabled = true; // 自动切换开关（默认开启）
    private final MutableLiveData<Boolean> _autoSwitchEnabled = new MutableLiveData<>(true);
    public LiveData<Boolean> getAutoSwitchEnabled() {
        return _autoSwitchEnabled;
    }

    // 历史会话列表数据
    private final MutableLiveData<List<ChatMessage>> _sessionHistory = new MutableLiveData<>();
    public final LiveData<List<ChatMessage>> sessionHistory = _sessionHistory;

    public ChatViewModel() {
        repository = new ChatRepository();
        // 初始化新会话
        repository.initSession(null);
        // 初始化模型
        switchModel(currentModelType);
    }

    public LiveData<Boolean> getLoadingState() {
        return isLoading;
    }

    public LiveData<com.example.myapplication.model.common.Result<ChatMessage>> getMessageResult() {
        return messageResult;
    }

    public void setModelType(int type) {
        if (this.currentModelType != type) {
            switchModel(type);
            // ========== 新增：手动切换时锁定模型，禁用自动切换 ==========
            ModelSmartMatcher.lockModel(type);
            autoSwitchEnabled = false;
            _autoSwitchEnabled.postValue(false);
        }
    }

    // ========== 新增：恢复自动切换 ==========
    public void restoreAutoSwitch() {
        ModelSmartMatcher.unlockModel();
        autoSwitchEnabled = true;
        _autoSwitchEnabled.postValue(true);
    }

    // 切换模型（原有逻辑保留，优化提示语）
    private void switchModel(int modelType) {
        this.currentModelType = modelType;
        currentChatModel = ChatModelFactory.createModel(modelType);

        // 发送模型切换提示语
        List<ChatMessage> currentList = _messageList.getValue();
        if (currentList == null) currentList = new ArrayList<>();

        ChatMessage tipMsg = new ChatMessage();
        tipMsg.setId(UUID.randomUUID().toString());
        tipMsg.setType(ChatMessage.TYPE_ROBOT);
        tipMsg.setModelType(modelType);
        // ========== 优化：使用匹配器的模型名称 ==========
        String modelName = ModelSmartMatcher.ModelType.fromIndex(modelType).getName();
        tipMsg.setContent("已切换至" + modelName + "，我将为你提供对应服务~");
        tipMsg.setTime(System.currentTimeMillis());

        currentList.add(tipMsg);
        _messageList.setValue(currentList);
    }

    public void sendMessage(String content) {
        if (Boolean.TRUE.equals(_isLoading.getValue())) return;

        List<ChatMessage> currentList = _messageList.getValue();
        if (currentList == null) currentList = new ArrayList<>();

        // ========== 核心新增：自动切换模型 ==========
        if (autoSwitchEnabled) {
            int matchModelIndex = ModelSmartMatcher.matchModelIndex(content);
            if (matchModelIndex != currentModelType) {
                switchModel(matchModelIndex);
            }
        }

        // 1. 添加用户消息（原有逻辑）
        ChatMessage userMsg = new ChatMessage(
                UUID.randomUUID().toString(),
                content,
                ChatMessage.TYPE_USER,
                currentModelType,
                System.currentTimeMillis()
        );
        currentList.add(userMsg);
        _messageList.setValue(currentList);

        // 异步保存用户消息
        new Thread(() -> repository.saveMessage(userMsg)).start();

        // 2. 设置加载状态
        _isLoading.setValue(true);

        // 3. 请求回复（原有逻辑）
        if (currentChatModel != null) {
            currentChatModel.sendMessage(content, currentList, new ChatModel.Callback<String>() {
                @Override
                public void onSuccess(String reply) {
                    _isLoading.postValue(false);
                    List<ChatMessage> updatedList = _messageList.getValue();
                    if (updatedList == null) updatedList = new ArrayList<>();

                    ChatMessage robotMsg = new ChatMessage(
                            UUID.randomUUID().toString(),
                            reply,
                            ChatMessage.TYPE_ROBOT,
                            currentModelType,
                            System.currentTimeMillis()
                    );
                    updatedList.add(robotMsg);
                    _messageList.postValue(updatedList);

                    // 发送成功结果
                    _messageResult.postValue(new com.example.myapplication.model.common.Result.Success<>(robotMsg));

                    // 异步保存机器人消息
                    new Thread(() -> repository.saveMessage(robotMsg)).start();
                }

                @Override
                public void onError(Throwable e) {
                    _isLoading.postValue(false);
                    _messageResult.postValue(new com.example.myapplication.model.common.Result.Error<>(new Exception(e)));
                }
            });
        } else {
            _isLoading.setValue(false);
            _messageResult.setValue(new com.example.myapplication.model.common.Result.Error<>(new Exception("模型初始化失败")));
        }
    }

    // 以下原有方法均保留，无需修改
    public void deleteMessage(ChatMessage message) {
        List<ChatMessage> currentList = _messageList.getValue();
        if (currentList != null) {
            currentList.remove(message);
            _messageList.setValue(currentList);
            new Thread(() -> repository.deleteMessage(message)).start();
        }
    }

    public void toggleCollect(ChatMessage message) {
        message.setCollected(!message.isCollected());
        new Thread(() -> repository.saveMessage(message)).start();
    }

    public void clearHistory() {
        repository.initSession(null);
        _messageList.setValue(new ArrayList<>());
        switchModel(currentModelType);
    }

    public void loadCurrentSessionMessages() {
        _messageList.setValue(new ArrayList<>());
        repository.getCurrentHistoryMessages().observeForever(messages -> {
            _messageList.postValue(messages);
        });
    }

    public void loadAllSessionHistory() {
        repository.getAllSessionLastMessages().observeForever(messages -> {
            _sessionHistory.postValue(messages);
        });
    }

    public void clearSession(String sessionId) {
        repository.clearSession(sessionId);
        if (sessionId.equals(repository.getCurrentSessionId())) {
            _messageList.setValue(new ArrayList<>());
        }
    }

    public void switchToSession(String sessionId) {
        repository.initSession(sessionId);
        _messageList.setValue(new ArrayList<>());
        repository.getCurrentHistoryMessages().observeForever(messages -> {
            _messageList.postValue(messages);
        });
    }

    public void clearAllHistory() {
        repository.clearAllHistory();
        _messageList.postValue(new ArrayList<>());
        if (_sessionHistory != null) {
            _sessionHistory.postValue(new ArrayList<>());
        }
        _errorMsg.postValue("所有历史记录已清空");
    }
}
