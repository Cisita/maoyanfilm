package com.example.maoyanfilm.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.maoyanfilm.R;
import com.example.maoyanfilm.model.TopRatedMovie;

import java.util.List;

/**
 * 最受好评电影榜单适配器（垂直列表，带排名序号）
 */
public class TopRatedAdapter extends RecyclerView.Adapter<TopRatedAdapter.ViewHolder> {

    private final List<TopRatedMovie> movieList;
    private OnClickListener clickListener;

    public interface OnClickListener {
        void onClick(TopRatedMovie movie);
    }

    public void setOnClickListener(OnClickListener listener) {
        this.clickListener = listener;
    }

    public TopRatedAdapter(List<TopRatedMovie> movieList) {
        this.movieList = movieList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_top_rated, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TopRatedMovie movie = movieList.get(position);

        // 排名序号（从1开始）
        holder.tvRank.setText(String.valueOf(position + 1));

        // 前3名用红色，后面用灰色
        if (position < 3) {
            holder.tvRank.setBackgroundResource(R.drawable.bg_rank_circle);
        } else {
            holder.tvRank.setBackgroundResource(R.drawable.bg_rank_gray);
        }

        // 海报
        String posterUrl = movie.getPoster(100, 140);
        Glide.with(holder.itemView.getContext())
                .load(posterUrl)
                .placeholder(R.drawable.ic_launcher_background)
                .into(holder.ivPoster);

        // 电影名称
        holder.tvName.setText(movie.getName());

        // 评分
        if (movie.hasScore()) {
            holder.tvScore.setText(movie.getScore());
        } else {
            holder.tvScore.setText("暂无");
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onClick(movie);
        });
    }

    @Override
    public int getItemCount() {
        return movieList != null ? movieList.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvRank;
        ImageView ivPoster;
        TextView tvName;
        TextView tvScore;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tv_rank);
            ivPoster = itemView.findViewById(R.id.iv_poster);
            tvName = itemView.findViewById(R.id.tv_name);
            tvScore = itemView.findViewById(R.id.tv_score);
        }
    }
}
