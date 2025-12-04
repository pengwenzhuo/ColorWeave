package com.example.colorweave;

import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ColorCardAdapter extends RecyclerView.Adapter<ColorCardAdapter.ViewHolder> {
    private static final String TAG = "ColorCardAdapter";
    private List<Integer> colors;

    public ColorCardAdapter(List<Integer> colors) {
        this.colors = (colors != null) ? colors : new ArrayList<>();
    }

    // 新增：数据更新方法
    public void updateColors(List<Integer> newColors) {
        this.colors = (newColors != null) ? newColors : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (parent == null) {
            Log.e(TAG, "Parent view group is null in onCreateViewHolder");
            // 返回一个空的ViewHolder作为安全保障
            return new ViewHolder(new View(parent != null ? parent.getContext() : null));
        }
        
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_color_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        if (holder == null) {
            Log.e(TAG, "ViewHolder is null in onBindViewHolder");
            return;
        }
        
        if (colors == null || colors.isEmpty() || position < 0 || position >= colors.size()) {
            Log.e(TAG, "Invalid colors list or position in onBindViewHolder");
            return;
        }
        
        try {
            int color = colors.get(position);
            
            // 安全地设置颜色块背景
            if (holder.colorBlock != null) {
                holder.colorBlock.setBackgroundColor(color);
            }
            
            // 安全地设置十六进制文本
            String hex = String.format("#%06X", (0xFFFFFF & color));
            if (holder.hexText != null) {
                holder.hexText.setText(hex);
                // 自动适配文字颜色（根据颜色亮度）
                holder.hexText.setTextColor(
                        ColorUtils.calculateLuminance(color) > 0.5 ? Color.BLACK : Color.WHITE
                );
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onBindViewHolder", e);
        }
    }

    @Override
    public int getItemCount() {
        return (colors != null) ? colors.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        View colorBlock;
        TextView hexText;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            if (itemView != null) {
                colorBlock = itemView.findViewById(R.id.colorBlock);
                hexText = itemView.findViewById(R.id.hexText);
            }
        }
    }
}