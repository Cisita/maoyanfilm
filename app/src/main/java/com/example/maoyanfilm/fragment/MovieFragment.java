package com.example.maoyanfilm.fragment;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.maoyanfilm.Constants;
import com.example.maoyanfilm.R;
import com.example.maoyanfilm.activity.CityPickerActivity;
import com.example.maoyanfilm.activity.MovieDetailActivity;
import com.example.maoyanfilm.activity.MovieListActivity;
import com.example.maoyanfilm.activity.SearchActivity;
import com.example.maoyanfilm.adapter.BannerAdapter;
import com.example.maoyanfilm.adapter.CategoryAdapter;
import com.example.maoyanfilm.adapter.MovieAdapter;
import com.example.maoyanfilm.adapter.TopRatedAdapter;
import com.example.maoyanfilm.model.ComingMovieResponse;
import com.example.maoyanfilm.model.HotMovieResponse;
import com.example.maoyanfilm.model.MostExpectedResponse;
import com.example.maoyanfilm.model.MovieModel;
import com.example.maoyanfilm.model.TopRatedResponse;
import com.example.maoyanfilm.network.RetrofitClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ==================== 电影首页 Fragment ====================
 *
 * 【页面结构（从上到下）】
 *   1. 城市选择 + 搜索栏（红色顶栏）
 *   2. Banner 轮播区（取热映前 5 部的海报，3 秒自动滚，底部圆点指示器）
 *   3. 分类入口栏（🎬电影/影院 🎤演唱会 🎭演出 … 共 9 个入口）
 *   4. "正在热映" 横向列表 + "全部 >" 按钮
 *   5. "即将上映" 横向列表 + "全部 >" 按钮
 *   6. "近期最受期待" 横向列表 + "全部 >" 按钮
 *   7. "最受好评电影 · TopN" 纵向排行榜（排名 + 海报 + 评分 + 购票）
 *
 * 【数据加载】
 *   4 个 API 并行发起（loadAllData），各自由 SafeCallback 包裹。
 *   城市切换时重新调用 loadAllData()。
 *
 * 【Banner 无限循环原理】
 *   - BannerAdapter.getItemCount() 返回 dataSize × 100（比如 5×100=500 页）
 *   - 起始位置设在 250 页（dataSize × 50），onBindViewHolder 用 position % dataSize 取数据
 *   - 自动滚动：每 3 秒当前页 +1，快到头时（cur ≥ total-5）无动画跳回中间
 *   - 这样用户感觉永远滚不完
 *
 * 【城市选择】
 *   使用 ActivityResultLauncher（替代废弃的 startActivityForResult）
 *   启动 CityPickerActivity → 用户选城市 → setResult 返回 → onActivityResult 回调更新
 *
 * 【Adapter 字段复用】
 *   hotAdapter / comingAdapter / expectedAdapter / topRatedAdapter
 *   都是字段级缓存，城市切换重新加载时直接替换 adapter 数据。
 */
public class MovieFragment extends Fragment {

    /** Banner getItemCount() 使用的倍率：dataSize × 100 实现"无限"循环 */
    private static final int BANNER_COUNT_MULTIPLIER = 100;

    // ---- 分类入口数据 ----
    private static final List<CategoryAdapter.Category> CATEGORIES = Arrays.asList(
            new CategoryAdapter.Category("🎬", "电影/影院"),
            new CategoryAdapter.Category("🎤", "演唱会"),
            new CategoryAdapter.Category("🎭", "演出"),
            new CategoryAdapter.Category("😂", "脱口秀"),
            new CategoryAdapter.Category("🎪", "话剧音乐剧"),
            new CategoryAdapter.Category("📽️", "预约放映"),
            new CategoryAdapter.Category("🎙️", "KTV"),
            new CategoryAdapter.Category("🏀", "体育赛事"),
            new CategoryAdapter.Category("🎨", "展览")
    );

    // ---- UI 控件 ----
    private TextView tvCity;
    private FrameLayout flBanner;
    private ViewPager2 vpBanner;
    private LinearLayout llDots;                           // Banner 圆点指示器容器
    private RecyclerView rvCategories, rvHotMovies, rvComingMovies, rvExpectedMovies, rvTopRated;
    private TextView tvTopRatedTitle;
    private View rootView;                                 // 用于判断 Fragment View 是否存活

    /** 当前城市 ID，默认北京=1，影响 comingList 和 mostExpected 接口参数 */
    private int currentCityId = 1;

    // ---- Adapter（字段缓存，切换城市时直接替换数据，避免重建） ----
    private MovieAdapter hotAdapter, comingAdapter, expectedAdapter;
    private TopRatedAdapter topRatedAdapter;

    /**
     * 城市选择器的 launcher。
     * 必须在 Fragment 创建时注册（字段初始化时机）而非 onCreate 中，
     * 否则会抛 IllegalStateException。
     */
    private final ActivityResultLauncher<Intent> cityPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    int cityId = data.getIntExtra(Constants.EXTRA_CITY_ID, currentCityId);
                    String cityName = data.getStringExtra(Constants.EXTRA_CITY_NAME);
                    // 只有真正换了城市才重载数据
                    if (cityName != null && cityId != currentCityId) {
                        currentCityId = cityId;
                        tvCity.setText(cityName);
                        loadAllData();
                        Toast.makeText(getContext(), "已切换到: " + cityName, Toast.LENGTH_SHORT).show();
                    }
                }
            });

    // ---- Banner 轮播控制 ----
    private final Handler bannerHandler = new Handler(Looper.getMainLooper());
    private Runnable bannerRunnable;                       // 自调度的轮播 Runnable

    // ======================== 生命周期 ========================

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_movie, container, false);
        initViews(rootView);
        setupRecyclerViews();
        setupCategories();
        loadAllData();          // 并行发起 4 个 API 请求
        return rootView;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // ★ 必须停掉轮播和清空 Handler 消息队列，防止 Fragment 销毁后 Runnable 还持有引用
        stopBannerAutoScroll();
        bannerHandler.removeCallbacksAndMessages(null);
        rootView = null;        // SafeCallback 通过检查 rootView 避免对已销毁 View 的操作
    }

    // ======================== 视图初始化 ========================

    /** findViewById + 设置各类点击监听 */
    private void initViews(View view) {
        // 城市选择
        tvCity = view.findViewById(R.id.tv_city);
        tvCity.setOnClickListener(v -> showCityPicker());

        // 搜索栏 → SearchActivity
        view.findViewById(R.id.layout_search).setOnClickListener(v -> {
            if (getContext() != null)
                startActivity(new Intent(getContext(), SearchActivity.class));
        });

        // Banner
        flBanner = view.findViewById(R.id.fl_banner_container);
        vpBanner = view.findViewById(R.id.vp_banner);
        llDots   = view.findViewById(R.id.ll_dots);

        // 各个 RecyclerView
        rvCategories    = view.findViewById(R.id.rv_categories);
        rvHotMovies     = view.findViewById(R.id.rv_hot_movies);
        rvComingMovies  = view.findViewById(R.id.rv_coming_movies);
        rvExpectedMovies = view.findViewById(R.id.rv_expected_movies);
        rvTopRated      = view.findViewById(R.id.rv_top_rated);
        tvTopRatedTitle = view.findViewById(R.id.tv_top_rated_title);

        // "全部 >" 按钮 → MovieListActivity，通过 type 参数区分热映/待映/期待
        view.findViewById(R.id.tv_all_hot).setOnClickListener(v ->
                startListActivity(Constants.LIST_HOT));
        view.findViewById(R.id.tv_all_coming).setOnClickListener(v ->
                startListActivity(Constants.LIST_COMING));
        view.findViewById(R.id.tv_all_expected).setOnClickListener(v ->
                startListActivity(Constants.LIST_EXPECTED));
    }

    /** 为每个 RecyclerView 设置 LayoutManager */
    private void setupRecyclerViews() {
        // 三个横向列表
        rvHotMovies.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvComingMovies.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvExpectedMovies.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        // 最受好评 → 纵向列表，禁止嵌套滚动（避免和 NestedScrollView 冲突）
        rvTopRated.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
        rvTopRated.setNestedScrollingEnabled(false);
    }

    /** 分类入口栏（横向滑动，9 个入口） */
    private void setupCategories() {
        rvCategories.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(new CategoryAdapter(CATEGORIES));
    }

    private void startListActivity(String type) {
        startActivity(new Intent(getContext(), MovieListActivity.class)
                .putExtra(Constants.EXTRA_LIST_TYPE, type));
    }

    // ======================== 数据加载 ========================

    /** 并行发起 4 个独立 API 请求 */
    private void loadAllData() {
        loadHotMovies();
        loadComingMovies();
        loadMostExpected();
        loadTopRatedMovies();
    }

    // ---- 正在热映 ----
    private void loadHotMovies() {
        RetrofitClient.getInstance().getApiService().getHotMovies()
                .enqueue(new SafeCallback<HotMovieResponse>() {
                    @Override protected void onSuccess(HotMovieResponse body) {
                        List<MovieModel> list = body.getMovieList();
                        if (list == null || list.isEmpty()) return;

                        hotAdapter = new MovieAdapter(list, MovieAdapter.DisplayMode.HOT);
                        hotAdapter.setOnMovieClickListener(MovieFragment.this::openDetail);
                        rvHotMovies.setAdapter(hotAdapter);

                        // 取前 5 部做 Banner 轮播
                        setupBanner(new ArrayList<>(
                                list.subList(0, Math.min(list.size(), 5))));
                    }
                });
    }

    // ---- 即将上映（依赖 currentCityId） ----
    private void loadComingMovies() {
        RetrofitClient.getInstance().getApiService().getComingMovies(currentCityId, 10)
                .enqueue(new SafeCallback<ComingMovieResponse>() {
                    @Override protected void onSuccess(ComingMovieResponse body) {
                        List<MovieModel> list = body.getComing();
                        if (list == null || list.isEmpty()) return;
                        comingAdapter = new MovieAdapter(list, MovieAdapter.DisplayMode.COMING);
                        comingAdapter.setOnMovieClickListener(MovieFragment.this::openDetail);
                        rvComingMovies.setAdapter(comingAdapter);
                    }
                });
    }

    // ---- 近期最受期待（依赖 currentCityId） ----
    private void loadMostExpected() {
        RetrofitClient.getInstance().getApiService().getMostExpectedMovies(currentCityId, 6, 0)
                .enqueue(new SafeCallback<MostExpectedResponse>() {
                    @Override protected void onSuccess(MostExpectedResponse body) {
                        List<MovieModel> list = body.getComing();
                        if (list == null || list.isEmpty()) return;
                        expectedAdapter = new MovieAdapter(list, MovieAdapter.DisplayMode.COMING);
                        expectedAdapter.setOnMovieClickListener(MovieFragment.this::openDetail);
                        rvExpectedMovies.setAdapter(expectedAdapter);
                    }
                });
    }

    // ---- 最受好评榜单 ----
    private void loadTopRatedMovies() {
        RetrofitClient.getInstance().getApiService().getTopRatedMovies()
                .enqueue(new SafeCallback<TopRatedResponse>() {
                    @Override protected void onSuccess(TopRatedResponse body) {
                        if (body.getMovieList() == null || body.getMovieList().isEmpty()) return;
                        tvTopRatedTitle.setText("最受好评电影 · Top" + body.getMovieList().size());
                        topRatedAdapter = new TopRatedAdapter(body.getMovieList());
                        topRatedAdapter.setOnClickListener(movie -> {
                            if (!isAdded() || getContext() == null) return;
                            // TopRatedMovie 的 score 是 String，需要解析
                            double score = 0;
                            try { score = Double.parseDouble(movie.getScore()); } catch (Exception ignored) {}
                            startActivity(new Intent(getContext(), MovieDetailActivity.class)
                                    .putExtra(Constants.EXTRA_MOVIE_ID,   movie.getMovieId())
                                    .putExtra(Constants.EXTRA_MOVIE_NAME, movie.getName())
                                    .putExtra(Constants.EXTRA_MOVIE_POSTER, movie.getPoster(300, 420))
                                    .putExtra(Constants.EXTRA_MOVIE_SCORE, score));
                        });
                        rvTopRated.setAdapter(topRatedAdapter);
                    }
                });
    }

    // ======================== Banner 轮播 ========================

    /**
     * 初始化 Banner：取热映前 5 部做无限循环轮播
     *
     * 【无限循环原理】
     *   - getItemCount() 返回 dataSize × 100
     *   - 起始位置 = dataSize × 50（范围中点）
     *   - onBindViewHolder: position % dataSize 取数据
     *   - 自动滚动：当前位置 +1，接近末尾时跳回中点（无动画）
     */
    private void setupBanner(List<MovieModel> bannerMovies) {
        if (!isAdded() || rootView == null || bannerMovies.isEmpty()) return;

        flBanner.setVisibility(View.VISIBLE);
        BannerAdapter adapter = new BannerAdapter(bannerMovies);
        adapter.setOnBannerClickListener(this::openDetail);
        vpBanner.setAdapter(adapter);

        int dataSize = bannerMovies.size();
        setupDots(dataSize);
        vpBanner.setCurrentItem(dataSize * 50, false);  // 从中间开始，向左向右都能滚
        vpBanner.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override public void onPageSelected(int position) {
                if (isAdded()) updateDots(position % dataSize);
            }
        });

        startBannerAutoScroll();
    }

    /** 动态创建圆点指示器（LinearLayout 中加 ImageView） */
    private void setupDots(int count) {
        if (!isAdded()) return;
        llDots.removeAllViews();
        for (int i = 0; i < count; i++) {
            ImageView dot = new ImageView(getContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(6, 0, 6, 0);
            dot.setLayoutParams(lp);
            dot.setImageResource(i == 0 ? R.drawable.dot_selected : R.drawable.dot_white);
            llDots.addView(dot);
        }
    }

    /** 更新圆点高亮 */
    private void updateDots(int position) {
        if (!isAdded()) return;
        for (int i = 0; i < llDots.getChildCount(); i++) {
            ImageView dot = (ImageView) llDots.getChildAt(i);
            if (dot != null) {
                dot.setImageResource(i == position ? R.drawable.dot_selected : R.drawable.dot_white);
            }
        }
    }

    /** 启动 3 秒间隔自动滚动。接近虚拟末尾时跳回中点避免动画异常 */
    private void startBannerAutoScroll() {
        stopBannerAutoScroll();
        int total = vpBanner.getAdapter() != null
                ? vpBanner.getAdapter().getItemCount() : 500;
        int realSize = total / BANNER_COUNT_MULTIPLIER;

        bannerRunnable = new Runnable() {
            @Override public void run() {
                if (!isAdded() || rootView == null) return;
                int cur = vpBanner.getCurrentItem();
                if (cur >= total - 5) {
                    // 到头了 → 无动画跳回中点，防止 ViewPager2 动画异常
                    vpBanner.setCurrentItem(realSize * 50 + (cur % realSize), false);
                } else {
                    vpBanner.setCurrentItem(cur + 1, true);
                }
                bannerHandler.postDelayed(this, 3000);
            }
        };
        bannerHandler.postDelayed(bannerRunnable, 3000);
    }

    private void stopBannerAutoScroll() {
        if (bannerRunnable != null) bannerHandler.removeCallbacks(bannerRunnable);
    }

    // ======================== 跳转详情页 ========================

    /** 统一入口：点击电影卡片 / Banner / 好评榜 → MovieDetailActivity */
    private void openDetail(MovieModel movie) {
        if (!isAdded() || getContext() == null) return;
        startActivity(new Intent(getContext(), MovieDetailActivity.class)
                .putExtra(Constants.EXTRA_MOVIE_ID,      movie.getId())
                .putExtra(Constants.EXTRA_MOVIE_NAME,    movie.getName())
                .putExtra(Constants.EXTRA_MOVIE_POSTER,  movie.getPosterUrl(300, 420))
                .putExtra(Constants.EXTRA_MOVIE_SCORE,   movie.getScore())
                .putExtra(Constants.EXTRA_MOVIE_STAR,    movie.getStarring())
                .putExtra(Constants.EXTRA_MOVIE_RELEASE, movie.getReleaseDate()));
    }

    // ======================== 城市选择 ========================

    private void showCityPicker() {
        cityPickerLauncher.launch(new Intent(getContext(), CityPickerActivity.class));
    }

    // ======================== 安全回调 ========================

    /**
     * Retrofit 回调的包装基类。
     * onResponse / onFailure 先检查 Fragment View 是否存活，
     * 避免网络回调到达时 Fragment 已销毁导致的崩溃。
     */
    private abstract class SafeCallback<T> implements Callback<T> {
        protected abstract void onSuccess(T body);

        @Override
        public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
            if (!isAdded() || rootView == null) return;       // Fragment View 已销毁，放弃回调
            try {
                if (response.isSuccessful() && response.body() != null) {
                    onSuccess(response.body());
                }
            } catch (Exception ignored) {
                // Gson 解析异常等静默处理
            }
        }

        @Override
        public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
            // 网络失败静默处理
        }
    }
}
