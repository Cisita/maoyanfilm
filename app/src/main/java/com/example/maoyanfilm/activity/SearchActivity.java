package com.example.maoyanfilm.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.maoyanfilm.Constants;
import com.example.maoyanfilm.R;
import com.example.maoyanfilm.model.SearchMovieItem;
import com.example.maoyanfilm.model.SearchSuggestResponse;
import com.example.maoyanfilm.network.RetrofitClient;
import com.example.maoyanfilm.util.SearchHistoryHelper;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ==================== 搜索页 ====================
 *
 * 【三种视图，互斥展示】
 *   1. "搜索历史" — 搜索框为空时显示（历史 RecyclerView + 清空按钮）
 *   2. "实时建议" — 用户输入时显示（suggest RecyclerView）
 *   3. "搜索结果" — 点击搜索后显示（result RecyclerView）
 *
 * 【防抖机制】
 *   scheduleSuggest() 通过 Handler.postDelayed(suggestRunnable, 300) 实现：
 *   用户连续输入时不发请求，停止输入 300ms 后才调 /search/suggest。
 *
 * 【搜索建议 → 详情页直跳】
 *   点击建议项 → 填充搜索框 + 光标移末尾 → 直接 startActivity 跳 MovieDetailActivity
 *   （不再走搜索结果列表，减少一步操作）
 *
 * 【搜索历史】
 *   由 SearchHistoryHelper 管理，SharedPreferences 持久化，最多 10 条。
 *   点击历史项 → 填入框内并执行搜索；长按 → 删除该条。
 *
 * 【搜索结果】
 *   调 /search/movies?keyword=xxx&ci=1 ，返回 JSON 数组（List&lt;SearchMovieItem&gt;）。
 *   点击结果项 → 跳转 MovieDetailActivity。
 */
public class SearchActivity extends AppCompatActivity {

    // ---- UI ----
    private EditText etSearch;
    private View layoutSuggest, layoutHistory;          // 建议区 + 历史区的根布局
    private RecyclerView rvSuggest, rvHistory, rvResults;
    private TextView tvEmpty, tvSearchBtn, tvClearHistory;

    // ---- 数据 ----
    private SearchHistoryHelper historyHelper;
    private final List<SearchSuggestResponse.MovieItem> suggestList = new ArrayList<>();
    private final List<SearchMovieItem> resultList = new ArrayList<>();
    private final List<String> historyList = new ArrayList<>();

    // ---- Adapter ----
    private SuggestAdapter suggestAdapter;
    private HistoryAdapter historyAdapter;
    private ResultAdapter resultAdapter;

    // ---- 防抖控制 ----
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable suggestRunnable;                   // 300ms 延迟执行的建议请求

    // ---- 搜索状态 ----
    private String currentKeyword = "";
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initSearch();
    }

    // ======================== 初始化 ========================

    private void initSearch() {
        setContentView(R.layout.activity_search);

        historyHelper = new SearchHistoryHelper(this);

        // 绑定视图
        etSearch       = findViewById(R.id.et_search);
        layoutSuggest  = findViewById(R.id.layout_suggest);
        layoutHistory  = findViewById(R.id.layout_history);
        rvSuggest      = findViewById(R.id.rv_suggest);
        rvHistory      = findViewById(R.id.rv_history);
        rvResults      = findViewById(R.id.rv_results);
        tvEmpty        = findViewById(R.id.tv_empty);
        tvSearchBtn    = findViewById(R.id.tv_search_btn);
        tvClearHistory = findViewById(R.id.tv_clear_history);

        // ---- 建议列表（输入时实时出现） ----
        suggestAdapter = new SuggestAdapter(suggestList, item -> {
            // 填充片名 + 光标移到末尾
            etSearch.setText(item.getName());
            etSearch.setSelection(etSearch.getText().length());
            historyHelper.add(item.getName());
            // 直接跳转详情页（不走搜索结果列表）
            startActivity(new Intent(this, MovieDetailActivity.class)
                    .putExtra(Constants.EXTRA_MOVIE_ID,      item.getId())
                    .putExtra(Constants.EXTRA_MOVIE_NAME,    item.getName())
                    .putExtra(Constants.EXTRA_MOVIE_POSTER,  item.getPoster())
                    .putExtra(Constants.EXTRA_MOVIE_SCORE,   item.getScore())
                    .putExtra(Constants.EXTRA_MOVIE_STAR,    item.getStarring())
                    .putExtra(Constants.EXTRA_MOVIE_RELEASE, item.getReleaseDate()));
        });
        rvSuggest.setLayoutManager(new LinearLayoutManager(this));
        rvSuggest.setAdapter(suggestAdapter);

        // ---- 历史列表（搜索框为空时显示） ----
        historyAdapter = new HistoryAdapter(historyList);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(historyAdapter);

        // ---- 搜索结果列表 ----
        resultAdapter = new ResultAdapter(resultList, item -> {
            Intent intent = new Intent(this, MovieDetailActivity.class);
            intent.putExtra(Constants.EXTRA_MOVIE_ID,      item.getId());
            intent.putExtra(Constants.EXTRA_MOVIE_NAME,    item.getName());
            intent.putExtra(Constants.EXTRA_MOVIE_POSTER,  item.getPoster());
            intent.putExtra(Constants.EXTRA_MOVIE_RELEASE, item.getReleaseDate());
            // SearchMovieItem.score 是 String，需要解析为 double
            try { intent.putExtra(Constants.EXTRA_MOVIE_SCORE, Double.parseDouble(item.getScore())); }
            catch (Exception ignored) {}
            startActivity(intent);
        });
        rvResults.setLayoutManager(new LinearLayoutManager(this));
        rvResults.setAdapter(resultAdapter);

        // ---- 按钮监听 ----
        findViewById(R.id.tv_back).setOnClickListener(v -> finish());
        tvSearchBtn.setOnClickListener(v -> {
            String kw = etSearch.getText().toString().trim();
            if (!kw.isEmpty()) performSearch(kw);
        });
        tvClearHistory.setOnClickListener(v -> {
            historyHelper.clear();
            refreshHistory();
        });

        // ---- TextWatcher：输入 → 建议 / 清空 → 历史 ----
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                if (s.toString().trim().isEmpty()) {
                    showHistory();
                } else {
                    scheduleSuggest(s.toString().trim());
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        etSearch.requestFocus();
        refreshHistory();
    }

    // ======================== 实时建议（防抖 300ms） ========================

    /**
     * 300ms 防抖：用户停止输入后 300ms 才真正发 API。
     * 每次新输入先取消上一次的延迟任务。
     */
    private void scheduleSuggest(String keyword) {
        if (suggestRunnable != null) searchHandler.removeCallbacks(suggestRunnable);
        suggestRunnable = () -> {
            RetrofitClient.getInstance().getApiService()
                    .getSearchSuggest(keyword, 1, -1)          // cityId=1 北京，stype=-1 全部类型
                    .enqueue(new Callback<SearchSuggestResponse>() {
                        @Override public void onResponse(@NonNull Call<SearchSuggestResponse> c,
                                                         @NonNull Response<SearchSuggestResponse> r) {
                            if (r.isSuccessful() && r.body() != null && r.body().isSuccess()
                                    && r.body().getMovies() != null) {
                                suggestList.clear();
                                suggestList.addAll(r.body().getMovies().getList());
                                suggestAdapter.notifyDataSetChanged();
                                showSuggest();
                            }
                        }
                        @Override public void onFailure(@NonNull Call<SearchSuggestResponse> c,
                                                        @NonNull Throwable t) {}
                    });
        };
        searchHandler.postDelayed(suggestRunnable, 300);
    }

    // ======================== 执行搜索 ========================

    /**
     * 调 /search/movies 执行关键字搜索。
     * 隐藏建议区、显示结果区，将关键词加入历史。
     */
    private void performSearch(String keyword) {
        if (isLoading) return;
        currentKeyword = keyword;
        resultList.clear();
        isLoading = true;

        // 切换到结果视图
        layoutSuggest.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        rvResults.setVisibility(View.VISIBLE);

        historyHelper.add(keyword);

        RetrofitClient.getInstance().getApiService()
                .searchMovies(keyword, 1, 0, 20)
                .enqueue(new Callback<List<SearchMovieItem>>() {
                    @Override public void onResponse(@NonNull Call<List<SearchMovieItem>> c,
                                                     @NonNull Response<List<SearchMovieItem>> r) {
                        isLoading = false;
                        if (r.isSuccessful() && r.body() != null) {
                            resultList.addAll(r.body());
                            resultAdapter.notifyDataSetChanged();
                            if (resultList.isEmpty()) tvEmpty.setVisibility(View.VISIBLE);
                        }
                    }
                    @Override public void onFailure(@NonNull Call<List<SearchMovieItem>> c,
                                                    @NonNull Throwable t) {
                        isLoading = false;
                        Toast.makeText(SearchActivity.this, "搜索失败", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ======================== 视图切换 ========================

    /** 显示搜索历史 */
    private void showHistory() {
        refreshHistory();
        layoutSuggest.setVisibility(View.VISIBLE);
        layoutHistory.setVisibility(View.VISIBLE);
        rvSuggest.setVisibility(View.GONE);
        rvResults.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.VISIBLE);
    }

    /** 显示实时建议 */
    private void showSuggest() {
        layoutSuggest.setVisibility(View.VISIBLE);
        layoutHistory.setVisibility(View.GONE);
        rvSuggest.setVisibility(View.VISIBLE);
        rvResults.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
    }

    /** 刷新历史列表（从 SharedPreferences 读取） */
    private void refreshHistory() {
        historyList.clear();
        historyList.addAll(historyHelper.getAll());
        historyAdapter.notifyDataSetChanged();
        layoutHistory.setVisibility(historyList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        searchHandler.removeCallbacksAndMessages(null);
    }

    // ======================== 建议适配器 ========================

    /** /search/suggest 返回的电影列表适配器 — 小海报 + 片名 + 分类/年份 */
    private static class SuggestAdapter extends RecyclerView.Adapter<SuggestAdapter.VH> {
        private final List<SearchSuggestResponse.MovieItem> items;
        private final OnItemClick click;
        interface OnItemClick { void onClick(SearchSuggestResponse.MovieItem item); }
        SuggestAdapter(List<SearchSuggestResponse.MovieItem> items, OnItemClick click) {
            this.items = items; this.click = click;
        }
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_suggest, p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            SearchSuggestResponse.MovieItem item = items.get(pos);
            h.tvName.setText(item.getName());
            String info = (item.getCategory() != null ? item.getCategory() : "")
                    + (item.getReleaseDate() != null ? " " + item.getReleaseDate() : "");
            h.tvInfo.setText(info.trim());
            if (item.getPoster() != null) Glide.with(h.ivPoster).load(item.getPoster()).into(h.ivPoster);
            h.itemView.setOnClickListener(v -> click.onClick(item));
        }
        @Override public int getItemCount() { return items.size(); }
        static class VH extends RecyclerView.ViewHolder {
            ImageView ivPoster; TextView tvName, tvInfo;
            VH(@NonNull View v) { super(v); ivPoster = v.findViewById(R.id.iv_poster); tvName = v.findViewById(R.id.tv_name); tvInfo = v.findViewById(R.id.tv_info); }
        }
    }

    // ======================== 历史适配器 ========================

    /** 搜索历史适配器 — 纯文字条目，支持点击搜索 + 长按删除 */
    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.VH> {
        private final List<String> items;
        HistoryAdapter(List<String> items) { this.items = items; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            TextView tv = new TextView(p.getContext());
            tv.setPadding(40, 32, 40, 32);
            tv.setTextColor(0xFF333333);
            tv.setTextSize(14);
            return new VH(tv);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            String kw = items.get(pos);
            h.tv.setText(kw);
            h.tv.setOnClickListener(v -> { etSearch.setText(kw); performSearch(kw); });
            h.tv.setOnLongClickListener(v -> {
                historyHelper.remove(kw);
                refreshHistory();
                Toast.makeText(SearchActivity.this, "已删除", Toast.LENGTH_SHORT).show();
                return true;
            });
        }
        @Override public int getItemCount() { return items.size(); }
        class VH extends RecyclerView.ViewHolder { TextView tv; VH(@NonNull View v) { super(v); tv = (TextView) v; } }
    }

    // ======================== 结果适配器 ========================

    /** /search/movies 返回的结果列表适配器 — 左海报 + 片名/英文名/评分/分类/上映日期 */
    private static class ResultAdapter extends RecyclerView.Adapter<ResultAdapter.VH> {
        private final List<SearchMovieItem> items;
        private final OnItemClick click;
        interface OnItemClick { void onClick(SearchMovieItem item); }
        ResultAdapter(List<SearchMovieItem> items, OnItemClick click) { this.items = items; this.click = click; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_search_result, p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            SearchMovieItem item = items.get(pos);
            h.tvName.setText(item.getName());
            h.tvEnName.setText(item.getEnName());
            h.tvCategory.setText(item.getCategory());
            h.tvRelease.setText(item.getReleaseDate());
            if (item.hasScore()) {
                h.tvScore.setText(item.getScore()); h.tvScore.setVisibility(View.VISIBLE);
            } else {
                h.tvScore.setVisibility(View.GONE);
            }
            if (item.getPoster() != null) Glide.with(h.ivPoster).load(item.getPoster()).into(h.ivPoster);
            h.itemView.setOnClickListener(v -> click.onClick(item));
        }
        @Override public int getItemCount() { return items.size(); }
        static class VH extends RecyclerView.ViewHolder {
            ImageView ivPoster; TextView tvName, tvEnName, tvScore, tvCategory, tvRelease;
            VH(@NonNull View v) { super(v);
                ivPoster   = v.findViewById(R.id.iv_poster);
                tvName     = v.findViewById(R.id.tv_name);
                tvEnName   = v.findViewById(R.id.tv_en_name);
                tvScore    = v.findViewById(R.id.tv_score);
                tvCategory = v.findViewById(R.id.tv_category);
                tvRelease  = v.findViewById(R.id.tv_release);
            }
        }
    }
}
