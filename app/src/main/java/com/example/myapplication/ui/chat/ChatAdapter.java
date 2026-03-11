package com.example.myapplication.ui.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.myapplication.R;
import com.example.myapplication.model.local.entity.ChatMessage;
import com.example.myapplication.util.TimeUtil;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private List<ChatMessage> messageList;
    private OnItemClickListener listener;

    public ChatAdapter(List<ChatMessage> messageList) {
        this.messageList = messageList;
    }
    
    public void addMessage(ChatMessage message) {
        if (!messageList.isEmpty() && messageList.get(messageList.size() - 1).getId().equals(message.getId())) {
            return;
        }
        this.messageList.add(message);
        notifyItemInserted(messageList.size() - 1);
    }

    public void setMessages(List<ChatMessage> messages) {
        this.messageList = messages;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return messageList.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == ChatMessage.TYPE_USER) {
            View view = inflater.inflate(R.layout.item_user_message, parent, false);
            return new UserMessageHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_robot_message, parent, false);
            return new RobotMessageHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage message = messageList.get(position);
        if (holder instanceof UserMessageHolder) {
            ((UserMessageHolder) holder).tvContent.setText(message.getContent());
            ((UserMessageHolder) holder).tvTime.setText(TimeUtil.formatTime(message.getTime()));
        } else if (holder instanceof RobotMessageHolder) {
            RobotMessageHolder robotHolder = (RobotMessageHolder) holder;
            robotHolder.tvContent.setText(message.getContent());
            robotHolder.tvTime.setText(TimeUtil.formatTime(message.getTime()));
            // 根据模型类型设置气泡颜色区分
            setBubbleColorByModel(robotHolder.tvContent, message.getModelType());
        }
        // 长按事件（删除/收藏）
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onLongClick(message, position);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return messageList.size();
    }

    private void setBubbleColorByModel(TextView tv, int modelType) {
        switch (modelType) {
            case 0: // 心理顾问
                tv.setBackgroundResource(R.drawable.bg_robot_bubble_psychology);
                break;
            case 1: // 日常顾问
                tv.setBackgroundResource(R.drawable.bg_robot_bubble_daily);
                break;
            case 2: // 疾病顾问
                tv.setBackgroundResource(R.drawable.bg_robot_bubble_medical);
                break;
            default:
                tv.setBackgroundResource(R.drawable.bg_robot_bubble_daily);
                break;
        }
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public interface OnItemClickListener {
        void onLongClick(ChatMessage message, int position);
    }

    static class UserMessageHolder extends RecyclerView.ViewHolder {
        TextView tvContent;
        TextView tvTime;

        public UserMessageHolder(@NonNull View itemView) {
            super(itemView);
            tvContent = itemView.findViewById(R.id.tv_content);
            tvTime = itemView.findViewById(R.id.tv_time);
        }
    }

    static class RobotMessageHolder extends RecyclerView.ViewHolder {
        TextView tvContent;
        TextView tvTime;

        public RobotMessageHolder(@NonNull View itemView) {
            super(itemView);
            tvContent = itemView.findViewById(R.id.tv_content);
            tvTime = itemView.findViewById(R.id.tv_time);
        }
    }
}
