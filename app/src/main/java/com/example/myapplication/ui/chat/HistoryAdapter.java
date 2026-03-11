package com.example.myapplication.ui.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.myapplication.R;
import com.example.myapplication.model.local.entity.ChatMessage;
import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
    private List<ChatMessage> data;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(String sessionId);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<ChatMessage> data) {
        this.data = data;
        notifyDataSetChanged();
    }

    public void clearData() {
        this.data = null;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatMessage msg = data.get(position);
        // 绑定数据（使用ChatMessage的工具方法）
        holder.tvContent.setText(msg.getPreviewContent());
        holder.tvTime.setText(msg.getFormatTime());
        holder.tvModel.setText(msg.getModelTypeName());

        // 点击条目切换会话
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(msg.getSessionId());
            }
        });

        // 长按删除该会话（可选）
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                // 可弹出确认框后删除
                // viewModel.clearSession(msg.getSessionId());
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return data == null ? 0 : data.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvContent, tvTime, tvModel;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvContent = itemView.findViewById(R.id.tv_history_content);
            tvTime = itemView.findViewById(R.id.tv_history_time);
            tvModel = itemView.findViewById(R.id.tv_history_model);
        }
    }
}
