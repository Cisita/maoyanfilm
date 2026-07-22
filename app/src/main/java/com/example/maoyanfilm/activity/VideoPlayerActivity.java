package com.example.maoyanfilm.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.maoyanfilm.Constants;
import com.example.maoyanfilm.R;
import com.example.maoyanfilm.model.HotMovieResponse;
import com.example.maoyanfilm.model.MovieDetailResponse;
import com.example.maoyanfilm.model.MovieModel;
import com.example.maoyanfilm.network.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 视频详情页 — 播放器 + 简介/评论 Tab + 推荐电影
 */
public class VideoPlayerActivity extends AppCompatActivity {

    private VideoView vvPlayer;
    private TextView tabIntro, tabComment;
    private View svIntro, svComment;
    private TextView tvVideoName, tvVideoDesc;
    private RecyclerView rvRecommend;
    private int movieId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_player);

        vvPlayer   = findViewById(R.id.vv_player);
        tabIntro   = findViewById(R.id.tab_intro);
        tabComment = findViewById(R.id.tab_comment);
        svIntro    = findViewById(R.id.sv_intro);
        svComment  = findViewById(R.id.sv_comment);
        tvVideoName = findViewById(R.id.tv_video_name);
        tvVideoDesc = findViewById(R.id.tv_video_desc);
        rvRecommend = findViewById(R.id.rv_recommend);

        rvRecommend.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        findViewById(R.id.tv_back).setOnClickListener(v -> finish());

        // Tab 切换
        tabIntro.setOnClickListener(v -> selectTab(true));
        tabComment.setOnClickListener(v -> selectTab(false));

        // 播放器
        String videoUrl = getIntent().getStringExtra("video_url");
        movieId = getIntent().getIntExtra("movie_id", 0);

        if (videoUrl != null && !videoUrl.isEmpty()) {
            MediaController controller = new MediaController(this);
            controller.setAnchorView(vvPlayer);
            vvPlayer.setMediaController(controller);
            vvPlayer.setVideoURI(Uri.parse(videoUrl));
            vvPlayer.start();
        }

        loadMovieInfo();
        loadRecommendations();
    }

    private void selectTab(boolean intro) {
        tabIntro.setTextColor(intro ? 0xFFFFFFFF : 0xFF888888);
        tabIntro.setTypeface(null, intro ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        tabComment.setTextColor(intro ? 0xFF888888 : 0xFFFFFFFF);
        tabComment.setTypeface(null, intro ? android.graphics.Typeface.NORMAL : android.graphics.Typeface.BOLD);
        svIntro.setVisibility(intro ? View.VISIBLE : View.GONE);
        svComment.setVisibility(intro ? View.GONE : View.VISIBLE);
    }

    private void loadMovieInfo() {
        if (movieId == 0) return;
        RetrofitClient.getInstance().getApiService().getMovieDetail(movieId)
                .enqueue(new Callback<MovieDetailResponse>() {
                    @Override public void onResponse(@NonNull Call<MovieDetailResponse> c,
                                                     @NonNull Response<MovieDetailResponse> r) {
                        if (r.isSuccessful() && r.body() != null && r.body().getMovie() != null) {
                            MovieDetailResponse.MovieDetail m = r.body().getMovie();
                            tvVideoName.setText(m.getVideoName() != null ? m.getVideoName() : m.getName());
                            tvVideoDesc.setText(m.getSynopsis() != null && !m.getSynopsis().isEmpty()
                                    ? m.getSynopsis() : "暂无简介");
                        }
                    }
                    @Override public void onFailure(@NonNull Call<MovieDetailResponse> c,
                                                    @NonNull Throwable t) {}
                });
    }

    private void loadRecommendations() {
        RetrofitClient.getInstance().getApiService().getHotMovies()
                .enqueue(new Callback<HotMovieResponse>() {
                    @Override public void onResponse(@NonNull Call<HotMovieResponse> c,
                                                     @NonNull Response<HotMovieResponse> r) {
                        if (r.isSuccessful() && r.body() != null && r.body().getMovieList() != null) {
                            List<MovieModel> list = r.body().getMovieList().subList(0,
                                    Math.min(10, r.body().getMovieList().size()));
                            rvRecommend.setAdapter(new RecommendAdapter(list));
                        }
                    }
                    @Override public void onFailure(@NonNull Call<HotMovieResponse> c,
                                                    @NonNull Throwable t) {}
                });
    }

    @Override protected void onPause() { super.onPause(); if (vvPlayer.isPlaying()) vvPlayer.pause(); }
    @Override protected void onDestroy() { super.onDestroy(); vvPlayer.stopPlayback(); }

    // ======================== 推荐卡片适配器 ========================

    private class RecommendAdapter extends RecyclerView.Adapter<RecommendAdapter.VH> {
        private final List<MovieModel> items;
        RecommendAdapter(List<MovieModel> items) { this.items = items; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext())
                    .inflate(R.layout.item_movie_card, p, false));
        }

        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            MovieModel m = items.get(pos);
            h.tvName.setText(m.getName());
            double score = m.getScore();
            if (score > 0) { h.tvScore.setText(String.valueOf(score)); h.tvScore.setVisibility(View.VISIBLE); }
            else h.tvScore.setVisibility(View.GONE);
            h.tvInfo.setText(m.getReleaseDate() != null ? m.getReleaseDate() : "");
            if (m.getPosterUrl(170, 230) != null) {
                Glide.with(h.ivPoster).load(m.getPosterUrl(170, 230)).into(h.ivPoster);
            }
            h.itemView.setOnClickListener(v -> openDetail(m));
        }

        @Override public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView ivPoster; TextView tvName, tvScore, tvInfo;
            VH(@NonNull View v) { super(v);
                ivPoster = v.findViewById(R.id.iv_poster);
                tvName   = v.findViewById(R.id.tv_name);
                tvScore  = v.findViewById(R.id.tv_score);
                tvInfo   = v.findViewById(R.id.tv_info);
            }
        }
    }

    private void openDetail(MovieModel m) {
        startActivity(new Intent(this, MovieDetailActivity.class)
                .putExtra(Constants.EXTRA_MOVIE_ID, m.getId())
                .putExtra(Constants.EXTRA_MOVIE_NAME, m.getName())
                .putExtra(Constants.EXTRA_MOVIE_POSTER, m.getPosterUrl(300, 420))
                .putExtra(Constants.EXTRA_MOVIE_SCORE, m.getScore())
                .putExtra(Constants.EXTRA_MOVIE_STAR, m.getStarring())
                .putExtra(Constants.EXTRA_MOVIE_RELEASE, m.getReleaseDate()));
    }
}
