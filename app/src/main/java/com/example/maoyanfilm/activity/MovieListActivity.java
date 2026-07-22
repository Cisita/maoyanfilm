package com.example.maoyanfilm.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.maoyanfilm.Constants;
import com.example.maoyanfilm.R;
import com.example.maoyanfilm.adapter.MovieAdapter;
import com.example.maoyanfilm.model.ComingMovieResponse;
import com.example.maoyanfilm.model.HotMovieResponse;
import com.example.maoyanfilm.model.MostExpectedResponse;
import com.example.maoyanfilm.model.MovieModel;
import com.example.maoyanfilm.network.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 电影列表页 — "全部 >" 跳转
 */
public class MovieListActivity extends AppCompatActivity {

    private RecyclerView rvList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movie_list);
        rvList = findViewById(R.id.rv_movie_list);
        rvList.setLayoutManager(new LinearLayoutManager(this));

        TextView tvTitle = findViewById(R.id.tv_title);
        findViewById(R.id.tv_back).setOnClickListener(v -> finish());

        String type = getIntent().getStringExtra(Constants.EXTRA_LIST_TYPE);
        if (Constants.LIST_COMING.equals(type)) {
            tvTitle.setText(R.string.label_coming);
            loadComing();
        } else if (Constants.LIST_EXPECTED.equals(type)) {
            tvTitle.setText(R.string.label_expected);
            loadExpected();
        } else {
            tvTitle.setText(R.string.label_hot);
            loadHot();
        }
    }

    private void loadHot() {
        RetrofitClient.getInstance().getApiService().getHotMovies()
                .enqueue(new Callback<HotMovieResponse>() {
                    @Override public void onResponse(@NonNull Call<HotMovieResponse> call,
                                                     @NonNull Response<HotMovieResponse> r) {
                        if (r.isSuccessful() && r.body() != null)
                            show(r.body().getMovieList(), MovieAdapter.DisplayMode.LIST);
                    }
                    @Override public void onFailure(@NonNull Call<HotMovieResponse> call,
                                                    @NonNull Throwable t) { onError(); }
                });
    }

    private void loadComing() {
        RetrofitClient.getInstance().getApiService().getComingMovies(1, 50)
                .enqueue(new Callback<ComingMovieResponse>() {
                    @Override public void onResponse(@NonNull Call<ComingMovieResponse> call,
                                                     @NonNull Response<ComingMovieResponse> r) {
                        if (r.isSuccessful() && r.body() != null)
                            show(r.body().getComing(), MovieAdapter.DisplayMode.LIST);
                    }
                    @Override public void onFailure(@NonNull Call<ComingMovieResponse> call,
                                                    @NonNull Throwable t) { onError(); }
                });
    }

    private void loadExpected() {
        RetrofitClient.getInstance().getApiService().getMostExpectedMovies(1, 30, 0)
                .enqueue(new Callback<MostExpectedResponse>() {
                    @Override public void onResponse(@NonNull Call<MostExpectedResponse> call,
                                                     @NonNull Response<MostExpectedResponse> r) {
                        if (r.isSuccessful() && r.body() != null)
                            show(r.body().getComing(), MovieAdapter.DisplayMode.LIST);
                    }
                    @Override public void onFailure(@NonNull Call<MostExpectedResponse> call,
                                                    @NonNull Throwable t) { onError(); }
                });
    }

    private void show(List<MovieModel> list, MovieAdapter.DisplayMode mode) {
        if (list == null || list.isEmpty()) {
            Toast.makeText(this, "暂无数据", Toast.LENGTH_SHORT).show();
            return;
        }
        MovieAdapter adapter = new MovieAdapter(list, mode);
        adapter.setOnMovieClickListener(m ->
                startActivity(new Intent(this, MovieDetailActivity.class)
                        .putExtra(Constants.EXTRA_MOVIE_ID,      m.getId())
                        .putExtra(Constants.EXTRA_MOVIE_NAME,    m.getName())
                        .putExtra(Constants.EXTRA_MOVIE_POSTER,  m.getPosterUrl(300, 420))
                        .putExtra(Constants.EXTRA_MOVIE_SCORE,   m.getScore())
                        .putExtra(Constants.EXTRA_MOVIE_STAR,    m.getStarring())
                        .putExtra(Constants.EXTRA_MOVIE_RELEASE, m.getReleaseDate())));
        rvList.setAdapter(adapter);
    }

    private void onError() {
        Toast.makeText(this, "加载失败", Toast.LENGTH_SHORT).show();
    }
}
