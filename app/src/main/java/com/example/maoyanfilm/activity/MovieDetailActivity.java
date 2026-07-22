package com.example.maoyanfilm.activity;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.maoyanfilm.Constants;
import com.example.maoyanfilm.R;
import com.example.maoyanfilm.model.MovieDetailResponse;
import com.example.maoyanfilm.network.RetrofitClient;
import com.example.maoyanfilm.view.StackedMediaView;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ==================== 电影详情页 ====================
 *
 * 【页面结构（从上到下）】
 *   1. 海报头图区（模糊背景 + 圆角 StackedMediaView + 片名/英文名/上映信息）
 *   2. 评分行（评分 / 想看 / 场次 三列）
 *   3. 想看 / 看过 切换按钮（心形/星形 selector）
 *   4. 类型标签（剧情、喜剧、IMAX 等）
 *   5. 剧情简介（超过 4 行可展开/收起，SpannableString "展开"/"收起"）
 *   6. 演职人员（导演+主演文字 + 演员头像卡片横滑）
 *   7. 底部固定购票栏（票价 + 立即购票按钮）
 *
 * 【数据加载】
 *   fillFromIntent() — 用 Intent 携带的 6 个字段快速填充 UI（0ms 延迟）
 *   loadMovieDetail() — 调 /movie/detail API → 用完整数据覆盖 UI（~1-2s）
 *   这种 "先占位、后填充" 的模式避免了白屏等待
 *
 * 【媒体轮播】
 *   StackedMediaView 接收海报 + 剧照 + 视频封面列表。
 *   仅 1 项时退化为静态圆角图，2+ 项时自动淡入淡出轮播。
 *
 * 【剧情展开/收起】
 *   使用 ViewTreeObserver.OnPreDrawListener 等待 TextView 布局完成，
 *   根据 getLineCount() 判断是否超过 4 行。
 *   通过 SpannableString + ClickableSpan 实现 "展开"/"收起" 的可点击文字。
 *
 * 【点击分发】
 *   - 海报 → 全屏 Dialog 大图
 *   - 图集 → PhotoGalleryActivity（ViewPager2 滑动浏览）
 *   - 视频 → VideoPlayerActivity（MediaController 播放）
 */
public class MovieDetailActivity extends AppCompatActivity {

    // ---- UI ----
    private ImageView ivBackdrop;
    private StackedMediaView stackedMedia;
    private TextView tvName, tvEnName, tvReleaseInfo;
    private TextView tvScore, tvWish, tvShowCount, tvDirector, tvPrice;
    private TextView tvSynopsis;
    private LinearLayout llTags, layoutScore;
    private RecyclerView rvCast;
    private Button btnWantSee, btnHaveSeen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movie_detail);

        // 绑定视图
        ivBackdrop   = findViewById(R.id.iv_backdrop);
        stackedMedia = findViewById(R.id.stacked_media);
        tvName       = findViewById(R.id.tv_name);
        tvEnName     = findViewById(R.id.tv_en_name);
        tvReleaseInfo = findViewById(R.id.tv_release_info);
        tvScore      = findViewById(R.id.tv_score);
        tvWish       = findViewById(R.id.tv_wish);
        tvShowCount  = findViewById(R.id.tv_show_count);
        tvSynopsis   = findViewById(R.id.tv_synopsis);
        tvDirector   = findViewById(R.id.tv_director);
        tvPrice      = findViewById(R.id.tv_price);
        llTags       = findViewById(R.id.ll_tags);
        layoutScore  = findViewById(R.id.layout_score);
        rvCast       = findViewById(R.id.rv_cast);
        btnWantSee   = findViewById(R.id.btn_want_see);
        btnHaveSeen  = findViewById(R.id.btn_have_seen);

        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_buy).setOnClickListener(v ->
                Toast.makeText(this, "购票功能开发中", Toast.LENGTH_SHORT).show());
        rvCast.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));

        // ---- 堆叠卡片点击分发 ----
        stackedMedia.setOnItemClickListener(item -> {
            if (item.type == StackedMediaView.TYPE_VIDEO && item.targetUrl != null) {
                // 视频 → 播放器页（进度条 + 全屏 + 简介/评论 Tab + 推荐）
                int mid = getIntent().getIntExtra(Constants.EXTRA_MOVIE_ID, 0);
                startActivity(new Intent(this, VideoPlayerActivity.class)
                        .putExtra("video_url", item.targetUrl)
                        .putExtra("movie_id", mid));
            } else if (item.type == StackedMediaView.TYPE_PHOTO && item.photos != null) {
                // 剧照 → ViewPager2 滑动浏览全部
                startActivity(new Intent(this, PhotoGalleryActivity.class)
                        .putExtra("photo_urls", item.photos.toArray(new String[0])));
            } else {
                // 海报 → 全屏 Dialog 大图
                showImageFullscreen(item.imageUrl);
            }
        });

        // 想看/看过：点击切换 selected 状态，selector 自动换图标
        btnWantSee.setOnClickListener(v -> btnWantSee.setSelected(!btnWantSee.isSelected()));
        btnHaveSeen.setOnClickListener(v -> btnHaveSeen.setSelected(!btnHaveSeen.isSelected()));

        fillFromIntent();       // 先用 Intent 数据快速渲染
        loadMovieDetail();       // 再调 API 用完整数据覆盖
    }

    // ======================== 全屏大图 ========================

    /** 全屏 Dialog 展示大图，点击关闭 */
    private void showImageFullscreen(String url) {
        if (url == null) return;
        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Glide.with(this).load(url).into(iv);
        iv.setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(iv);
        dialog.show();
    }

    // ======================== 剧情展开/收起 ========================

    /**
     * 剧情展开/收起初始化。
     * 先设 maxLines=MAX 让 TextView 完整渲染，通过 OnPreDrawListener
     * 等布局完成后再检查实际行数。超过 4 行则截断并显示 "展开"。
     */
    private void setupExpandableSynopsis(TextView tv, String fullText) {
        tv.setMaxLines(Integer.MAX_VALUE);
        tv.setText(fullText);
        tv.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                tv.getViewTreeObserver().removeOnPreDrawListener(this);
                if (tv.getLayout() == null || tv.getLineCount() <= 4) return true;
                showCollapsed(tv, fullText);
                return true;
            }
        });
    }

    /** 折叠态：显示前 4 行 + "... 展开" */
    private void showCollapsed(TextView tv, String full) {
        tv.setMaxLines(4);
        tv.setText(full);
        tv.post(() -> {
            if (tv.getLayout() == null) return;
            String suffix = "... 展开";
            int lineEnd = tv.getLayout().getLineEnd(Math.min(3, tv.getLayout().getLineCount() - 1));
            int cut = lineEnd - suffix.length() + 3;
            if (cut <= 0) cut = Math.max(lineEnd - 10, 0);
            String shortText = full.substring(0, Math.min(cut, full.length())).trim() + "...";

            SpannableStringBuilder builder = new SpannableStringBuilder(shortText);
            appendClickSpan(builder, " 展开", () -> showExpanded(tv, full), "#999999");
            tv.setText(builder);
            tv.setMovementMethod(LinkMovementMethod.getInstance());
            tv.setHighlightColor(Color.TRANSPARENT);
        });
    }

    /** 展开态：全文 + " 收起" */
    private void showExpanded(TextView tv, String full) {
        tv.setMaxLines(Integer.MAX_VALUE);
        SpannableStringBuilder builder = new SpannableStringBuilder(full);
        appendClickSpan(builder, " 收起", () -> showCollapsed(tv, full), "#999999");
        tv.setText(builder);
        tv.setMovementMethod(LinkMovementMethod.getInstance());
        tv.setHighlightColor(Color.TRANSPARENT);
    }

    /** 往 SpannableStringBuilder 末尾追加一段可点击文字 */
    private void appendClickSpan(SpannableStringBuilder builder, String text,
                                  Runnable action, String color) {
        int start = builder.length();
        builder.append(text);
        SpannableString span = new SpannableString(text);
        span.setSpan(new ClickableSpan() {
            @Override public void onClick(@NonNull View w) { action.run(); }
            @Override public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setUnderlineText(false);
            }
        }, 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.setSpan(new ForegroundColorSpan(Color.parseColor(color)),
                0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        builder.replace(start, builder.length(), span);
    }

    // ======================== 数据填充 ========================

    /** Phase 1: Intent 携带的基础数据快速渲染（海报、片名、评分） */
    private void fillFromIntent() {
        String name    = getIntent().getStringExtra(Constants.EXTRA_MOVIE_NAME);
        String poster  = getIntent().getStringExtra(Constants.EXTRA_MOVIE_POSTER);
        double score   = getIntent().getDoubleExtra(Constants.EXTRA_MOVIE_SCORE, 0);
        String starring = getIntent().getStringExtra(Constants.EXTRA_MOVIE_STAR);
        String release  = getIntent().getStringExtra(Constants.EXTRA_MOVIE_RELEASE);

        if (name != null) tvName.setText(name);
        if (poster != null) Glide.with(this).load(poster).into(ivBackdrop);
        if (score > 0) { layoutScore.setVisibility(View.VISIBLE); tvScore.setText(String.valueOf(score)); }
        if (starring != null) tvDirector.setText("主演：" + starring);
        if (release != null) tvReleaseInfo.setText(release);
    }

    /** Phase 2: API 返回完整数据覆盖 UI */
    private void loadMovieDetail() {
        int movieId = getIntent().getIntExtra(Constants.EXTRA_MOVIE_ID, 0);
        if (movieId == 0) return;

        RetrofitClient.getInstance().getApiService().getMovieDetail(movieId)
                .enqueue(new Callback<MovieDetailResponse>() {
                    @Override public void onResponse(@NonNull Call<MovieDetailResponse> c,
                                                     @NonNull Response<MovieDetailResponse> r) {
                        if (r.isSuccessful() && r.body() != null && r.body().getMovie() != null)
                            fillFromApi(r.body().getMovie(), r.body().getCelebrities());
                    }
                    @Override public void onFailure(@NonNull Call<MovieDetailResponse> c,
                                                    @NonNull Throwable t) {}
                });
    }

    /** 用完整 API 数据刷新全部 UI */
    private void fillFromApi(MovieDetailResponse.MovieDetail m,
                             List<MovieDetailResponse.Celebrity> celebrities) {
        List<String> photos = m.getPhotos();
        String poster = m.getPoster(300, 420);
        if (poster != null) Glide.with(this).load(poster).into(ivBackdrop);

        // ===== 堆叠卡片：海报 + 剧照 + 视频封面 =====
        List<StackedMediaView.MediaItem> mediaItems = new ArrayList<>();
        if (poster != null) mediaItems.add(new StackedMediaView.MediaItem(
                StackedMediaView.TYPE_POSTER, poster, poster, null));
        if (photos != null) {
            mediaItems.add(new StackedMediaView.MediaItem(
                    StackedMediaView.TYPE_PHOTO, photos.get(0), null, photos));
        }
        if (m.getVideoUrl() != null && !m.getVideoUrl().isEmpty()) {
            // 视频封面：VIP 图 > 海报，都没有就不添加
            String videoCover = (m.getVideoImage() != null && !m.getVideoImage().isEmpty())
                    ? m.getVideoImage() : (poster != null ? poster : "");
            if (!videoCover.isEmpty())
                mediaItems.add(new StackedMediaView.MediaItem(
                        StackedMediaView.TYPE_VIDEO, videoCover, m.getVideoUrl(), null));
        }
        if (!mediaItems.isEmpty()) stackedMedia.setMediaItems(mediaItems);

        // ===== 基本信息 =====
        if (m.getName() != null) tvName.setText(m.getName());
        if (m.getEnName() != null && !m.getEnName().isEmpty()) tvEnName.setText(m.getEnName());

        StringBuilder release = new StringBuilder();
        if (m.getPubDesc() != null) release.append(m.getPubDesc());
        else if (m.getReleaseDate() != null) release.append(m.getReleaseDate()).append("上映");
        if (m.getRegions() != null && !m.getRegions().isEmpty())
            release.append(" / ").append(m.getRegions().replace(",", " "));
        tvReleaseInfo.setText(release.toString());

        // 评分（有分数才显示评分区）
        if (m.hasScore()) {
            layoutScore.setVisibility(View.VISIBLE);
            tvScore.setText(String.valueOf(m.getScore()));
        }

        // 想看 + 场次（万级格式化）
        tvWish.setText(m.getWishCount() > 0 ? formatCount(m.getWishCount()) : "--");
        tvShowCount.setText(m.getShowCount() > 0 ? formatCount(m.getShowCount()) : "--");

        // ===== 类型标签 =====
        llTags.removeAllViews();
        if (m.getCategory() != null && !m.getCategory().isEmpty()) addTag(m.getCategory());
        if (m.getDuration() > 0) addTag(m.getDuration() + "分钟");
        if (m.getVersion() != null && !m.getVersion().isEmpty()) addTag(m.getVersion());

        // ===== 剧情（可展开/收起） =====
        String synopsis = m.getSynopsis();
        if (synopsis != null && !synopsis.isEmpty()) {
            setupExpandableSynopsis(tvSynopsis, synopsis);
        } else {
            tvSynopsis.setText("暂无剧情简介");
        }

        // ===== 演职人员 =====
        StringBuilder staff = new StringBuilder();
        if (m.getDirector() != null && !m.getDirector().isEmpty())
            staff.append("导演：").append(m.getDirector());
        if (m.getStarring() != null && !m.getStarring().isEmpty())
            staff.append("\n主演：").append(m.getStarring());
        tvDirector.setText(staff.toString());

        if (celebrities != null && !celebrities.isEmpty())
            rvCast.setAdapter(new CastAdapter(celebrities));

        // ===== 票价 =====
        tvPrice.setText(m.getPrice() > 0 ? m.getPrice() + "元起" : "暂无票价");
    }

    /** 整数格式化：>= 10000 显示为 "x.x万" */
    private String formatCount(int n) {
        if (n >= 10000) return String.format("%.1f万", n / 10000.0);
        return String.valueOf(n);
    }

    /** 添加圆角灰色 Tag */
    private void addTag(String text) {
        TextView tag = new TextView(this);
        tag.setText(text);
        tag.setTextSize(11);
        tag.setTextColor(Color.parseColor("#666666"));
        tag.setBackgroundResource(R.drawable.bg_tag);
        tag.setPadding(16, 6, 16, 6);
        tag.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 10, 0);
        tag.setLayoutParams(lp);
        llTags.addView(tag);
    }

    // ======================== 演员卡片 ========================

    /** 从 API 的 celebrities 数组加载真实头像的横滑卡片适配器 */
    private static class CastAdapter extends RecyclerView.Adapter<CastAdapter.VH> {
        private final List<MovieDetailResponse.Celebrity> items;
        CastAdapter(List<MovieDetailResponse.Celebrity> items) { this.items = items; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_cast, p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            MovieDetailResponse.Celebrity c = items.get(pos);
            h.tvName.setText(c.getName() != null ? c.getName() : "");
            h.tvRole.setText(c.getRole() != null ? c.getRole() : "");
            if (c.getAvatar() != null && !c.getAvatar().isEmpty()) {
                Glide.with(h.itemView).load(c.getAvatar()).circleCrop()
                        .placeholder(R.drawable.bg_avatar_placeholder).into(h.ivAvatar);
            }
        }
        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            ImageView ivAvatar; TextView tvName, tvRole;
            VH(@NonNull View v) {
                super(v);
                ivAvatar = v.findViewById(R.id.iv_avatar);
                tvName   = v.findViewById(R.id.tv_name);
                tvRole   = v.findViewById(R.id.tv_role);
            }
        }
    }
}
