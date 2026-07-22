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
import com.example.maoyanfilm.model.MovieModel;

import java.util.List;

/**
 * Banner 轮播图适配器
 */
public class BannerAdapter extends RecyclerView.Adapter<BannerAdapter.ViewHolder> {

    private final List<MovieModel> bannerMovies;
    private OnBannerClickListener clickListener;

    public interface OnBannerClickListener {
        void onBannerClick(MovieModel movie);
    }

    public void setOnBannerClickListener(OnBannerClickListener listener) {
        this.clickListener = listener;
    }

    public BannerAdapter(List<MovieModel> bannerMovies) {
        this.bannerMovies = bannerMovies;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_banner, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        // 取模实现无限循环（position 可能远超 list 大小）
        MovieModel movie = bannerMovies.get(position % bannerMovies.size());

        // 加载海报（大尺寸）
        String posterUrl = movie.getPosterUrl(360, 500);
        Glide.with(holder.itemView.getContext())
                .load(posterUrl)
                .placeholder(android.R.color.darker_gray)
                .into(holder.ivBanner);

        // 电影名称
        holder.tvTitle.setText(movie.getName());

        // 评分
        double score = movie.getScore();
        if (score > 0) {
            holder.tvScore.setText(String.valueOf(score));
        } else {
            holder.tvScore.setText("即将上映");
        }

        // 点击事件
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onBannerClick(movie);
            }
        });
    }

    @Override
    public int getItemCount() {
        // 返回 100 倍实现循环（太大导致 ViewPager2 动画异常）
        return bannerMovies != null && !bannerMovies.isEmpty()
                ? bannerMovies.size() * 100 : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivBanner;
        TextView tvTitle;
        TextView tvScore;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivBanner = itemView.findViewById(R.id.iv_banner);
            tvTitle = itemView.findViewById(R.id.tv_banner_title);
            tvScore = itemView.findViewById(R.id.tv_banner_score);
        }
    }
}
