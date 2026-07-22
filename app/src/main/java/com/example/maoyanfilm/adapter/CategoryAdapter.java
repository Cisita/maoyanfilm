package com.example.maoyanfilm.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.maoyanfilm.R;

import java.util.List;

/**
 * 首页分类入口适配器（电影/影院、演唱会、演出、脱口秀…）
 */
public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    // 分类数据：图标 + 名称
    public static class Category {
        public final String icon;
        public final String name;

        public Category(String icon, String name) {
            this.icon = icon;
            this.name = name;
        }
    }

    private final List<Category> categories;

    public CategoryAdapter(List<Category> categories) {
        this.categories = categories;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Category cat = categories.get(position);
        holder.tvIcon.setText(cat.icon);
        holder.tvName.setText(cat.name);

        holder.itemView.setOnClickListener(v -> {
            String msg = "点击了: " + cat.name + "（功能开发中）";
            Toast.makeText(v.getContext(), msg, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public int getItemCount() {
        return categories != null ? categories.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvIcon, tvName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvIcon = itemView.findViewById(R.id.tv_icon);
            tvName = itemView.findViewById(R.id.tv_name);
        }
    }
}
