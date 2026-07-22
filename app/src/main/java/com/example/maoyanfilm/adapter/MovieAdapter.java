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
 * ==================== 电影卡片适配器 ====================
 *
 * 一套适配器通过 DisplayMode 枚举支持 3 种显示形态：
 *
 *   HOT    → item_movie_card.xml   小竖卡（主页"正在热映"横滑列表）
 *            显示：海报 + 片名 + 评分 + 放映信息
 *
 *   COMING → item_movie_card.xml   小竖卡（主页"即将上映"/"近期最受期待"横滑列表）
 *            显示：海报 + 片名 + 想看人数 + 上映标题
 *
 *   LIST   → item_movie_row.xml    全宽横条（"全部 >" 列表页）
 *            显示：海报 + 片名 + 评分 + 主演 + 放映信息 + 购票按钮
 *
 * 【多布局切换原理】
 *   getItemViewType() 根据 mode 返回 TYPE_CARD 或 TYPE_ROW，
 *   onCreateViewHolder() 根据 viewType inflate 不同布局文件。
 *   ViewHolder 中所有可选字段（tvStarring、btnBuy 等）做了 null 安全防护。
 */
public class MovieAdapter extends RecyclerView.Adapter<MovieAdapter.ViewHolder> {

    public enum DisplayMode {
        /** 正在热映 — 小竖卡：评分 + 放映信息 */
        HOT,
        /** 即将上映/期待 — 小竖卡：想看人数 + 上映标题 */
        COMING,
        /** 列表页 — 全宽横条卡：海报 + 详细 + 购票按钮 */
        LIST
    }

    private static final int TYPE_CARD = 0;   // item_movie_card.xml 小竖卡
    private static final int TYPE_ROW  = 1;   // item_movie_row.xml 全宽横条

    private final List<MovieModel> movieList;
    private final DisplayMode mode;
    private OnMovieClickListener clickListener;

    /** 点击回调 */
    public interface OnMovieClickListener {
        void onMovieClick(MovieModel movie);
    }

    public void setOnMovieClickListener(OnMovieClickListener listener) {
        this.clickListener = listener;
    }

    public MovieAdapter(List<MovieModel> movieList, DisplayMode mode) {
        this.movieList = movieList;
        this.mode = mode;
    }

    /** 根据模式决定用哪种布局 */
    @Override
    public int getItemViewType(int position) {
        return mode == DisplayMode.LIST ? TYPE_ROW : TYPE_CARD;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == TYPE_ROW ? R.layout.item_movie_row : R.layout.item_movie_card;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new ViewHolder(view, viewType);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MovieModel movie = movieList.get(position);

        holder.tvName.setText(movie.getName());

        // 海报：横条用小尺寸 (100×140)，竖卡用大尺寸 (170×230)
        if (holder.ivPoster != null) {
            String url = holder.getItemViewType() == TYPE_ROW
                    ? movie.getPosterUrl(100, 140) : movie.getPosterUrl(170, 230);
            Glide.with(holder.itemView.getContext())
                    .load(url)
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(holder.ivPoster);
        }

        // 评分（有分显示分数，无分显示"暂无评分"）
        double score = movie.getScore();
        if (holder.tvScoreLabel != null && holder.tvScore != null) {
            if (score > 0) {
                holder.tvScoreLabel.setText(R.string.label_score);
                holder.tvScore.setText(String.valueOf(score));
                holder.tvScore.setVisibility(View.VISIBLE);
            } else {
                holder.tvScoreLabel.setText(R.string.label_no_score);
                holder.tvScore.setVisibility(View.GONE);
            }
        }

        // 主演（只有横条卡片有）
        if (holder.tvStarring != null) {
            String s = movie.getStarring();
            holder.tvStarring.setText(s != null ? "主演：" + s : "");
        }

        // 底部信息行：热映/列表 → 放映信息；待映 → 上映标题或想看人数
        if (holder.tvInfo != null) {
            if (mode == DisplayMode.HOT || mode == DisplayMode.LIST) {
                String info = movie.getShowInfo();
                holder.tvInfo.setText(info != null ? info : "");
            } else {
                String title = movie.getComingTitle();
                holder.tvInfo.setText(title != null && !title.isEmpty()
                        ? title
                        : holder.itemView.getContext().getString(R.string.label_wish, movie.getWishCount()));
            }
        }

        // 购票按钮点击（只有横条卡片有）
        if (holder.btnBuy != null) {
            holder.btnBuy.setOnClickListener(v -> {
                if (clickListener != null) clickListener.onMovieClick(movie);
            });
        }

        // 整卡点击 → 跳转详情
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onMovieClick(movie);
        });
    }

    @Override
    public int getItemCount() {
        return movieList != null ? movieList.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPoster;
        TextView tvName, tvScoreLabel, tvScore, tvInfo, tvStarring, btnBuy;

        ViewHolder(@NonNull View itemView, int viewType) {
            super(itemView);
            ivPoster    = itemView.findViewById(R.id.iv_poster);
            tvName      = itemView.findViewById(R.id.tv_name);
            tvScoreLabel = itemView.findViewById(R.id.tv_score_label);
            tvScore     = itemView.findViewById(R.id.tv_score);
            tvInfo      = itemView.findViewById(R.id.tv_info);
            tvStarring  = itemView.findViewById(R.id.tv_starring);  // 横条专用
            btnBuy      = itemView.findViewById(R.id.btn_buy);       // 横条专用
        }
    }
}
