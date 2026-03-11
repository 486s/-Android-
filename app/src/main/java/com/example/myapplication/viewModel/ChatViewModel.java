package com.example.myapplication.viewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.myapplication.base.BaseViewModel;
import com.example.myapplication.model.local.entity.ChatMessage;
import com.example.myapplication.model.remote.api.ChatModel;
import com.example.myapplication.model.factory.ChatModelFactory;
import com.example.myapplication.model.repository.ChatRepository;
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
        }
    }
    
    // 切换模型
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
        tipMsg.setContent("已切换至" + currentChatModel.getModelName() + "，我将为你提供对应服务~");
        tipMsg.setTime(System.currentTimeMillis());
        
        currentList.add(tipMsg);
        _messageList.setValue(currentList);
        
        // 切换模型时不强制清空历史，但需要确保新产生的消息在当前会话中
        // 如果需要清空历史（UI上），可以在这里处理
        // _messageList.setValue(new ArrayList<>()); 
    }

    public void sendMessage(String content) {
        if (Boolean.TRUE.equals(_isLoading.getValue())) return;

        List<ChatMessage> currentList = _messageList.getValue();
        if (currentList == null) currentList = new ArrayList<>();

        // 1. 添加用户消息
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

        // 3. 请求回复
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
                    // _errorMsg.postValue("发送失败: " + e.getMessage()); // 可选：保留或仅使用Result
                    _messageResult.postValue(new com.example.myapplication.model.common.Result.Error<>(new Exception(e)));
                }
            });
        } else {
             _isLoading.setValue(false);
             _messageResult.setValue(new com.example.myapplication.model.common.Result.Error<>(new Exception("模型初始化失败")));
        }
    }
    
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
        // 创建新会话
        repository.initSession(null);
        _messageList.setValue(new ArrayList<>());
        
        // 重新发送欢迎语/模型提示语
        switchModel(currentModelType);
    }

    // 1. 加载当前会话的历史消息
    public void loadCurrentSessionMessages() {
        _messageList.setValue(new ArrayList<>()); // 清空临时列表
        repository.getCurrentHistoryMessages().observeForever(messages -> {
            _messageList.postValue(messages);
        });
    }

    // 2. 加载所有历史会话（用于历史列表）
    public void loadAllSessionHistory() {
        repository.getAllSessionLastMessages().observeForever(messages -> {
            _sessionHistory.postValue(messages);
        });
    }

    // 3. 清空指定会话
    public void clearSession(String sessionId) {
        repository.clearSession(sessionId);
        if (sessionId.equals(repository.getCurrentSessionId())) {
            _messageList.setValue(new ArrayList<>()); // 清空当前列表
        }
    }


    // 切换到指定历史会话
    public void switchToSession(String sessionId) {
        // 1. 通知 repository 切换会话
        repository.initSession(sessionId);
        // 2. 清空当前消息列表，准备加载新会话数据
        _messageList.setValue(new ArrayList<>());
        // 3. 加载新会话的历史消息
        repository.getCurrentHistoryMessages().observeForever(messages -> {
            _messageList.postValue(messages);
        });
    }

    public void clearAllHistory() {
        // 1. 调用Repository清空数据库（子线程执行，避免ANR）
        repository.clearAllHistory();

        // 2. 清空UI层的消息列表（主线程更新）
        _messageList.postValue(new ArrayList<>());

        // 3. 清空历史会话列表（可选，若需要同步更新历史列表页面）
        if (_sessionHistory != null) {
            _sessionHistory.postValue(new ArrayList<>());
        }

        // 4. 可选：给出清空成功的提示（可根据需求删除）
        _errorMsg.postValue("所有历史记录已清空");
    }
}
