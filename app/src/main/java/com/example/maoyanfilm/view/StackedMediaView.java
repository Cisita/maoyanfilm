package com.example.maoyanfilm.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.graphics.Outline;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

/**
 * ==================== 媒体卡片轮播控件 ====================
 *
 * 【设计思路】
 *   内部维护两张 ImageView（cardA / cardB），始终只有一张可见。
 *   切换时：下一张先加载好图片（alpha=0），然后旧卡淡出、新卡淡入。
 *   这种"双缓冲"方案避免了切换时的闪烁和空白。
 *
 * 【为什么用两张而不是多张】
 *   两张就够：一张显示，一张备用。切换时互换角色。
 *   showingA 标志位记录"当前显示的是 A 还是 B"。
 *
 * 【三种显示模式】
 *   1. 无数据          → 整个控件隐藏 (GONE)
 *   2. 仅海报 (size=1) → 显示一张静态圆角图，不轮播，不显示标签
 *   3. 多张 (size>1)   → 带标签的轮播模式，每 3.5 秒自动切换
 *
 * 【轮播逻辑】
 *   switchToNext() 每一步做的事情：
 *     ① 算出下一张的索引 next = (current + 1) % total
 *     ② 决定谁当"新卡"谁当"旧卡"（取决于 showingA）
 *     ③ 给新卡加载图片（此时新卡 alpha=0，用户看不见）
 *     ④ 旧卡 alpha 从 1→0（淡出动画 400ms）
 *     ⑤ 新卡 alpha 从 0→1（淡入动画 400ms）
 *     ⑥ 翻转 showingA 标志，更新 currentIndex
 *
 * 【如何修改切换动画】
 *   把 switchToNext() 里的 animate().alpha(...) 换成你想要的动画。
 *   比如：
 *     - 缩放: inCard.animate().scaleX(1f).scaleY(1f).setDuration(400)
 *     - 平移: inCard.animate().translationX(0).setDuration(400)
 *     - 翻转: 用 ObjectAnimator + Camera 做 3D 旋转
 *
 * 【如何让新卡从不同方向飞入】
 *   在 switchToNext() 中，给 inCard 设置初始偏移再动画归位：
 *     inCard.setTranslationX(200);                     // 从右侧 200px 外
 *     inCard.animate().translationX(0).setDuration(400); // 滑入
 *   同理旧卡可以飞出去：outCard.animate().translationX(-200)
 *
 * 【如何显示多张堆叠效果】
 *   内部再加一张 ImageView cardC 作为"底层卡片"。
 *   在 switchToNext() 中不淡入淡出，而是：
 *     ① 底层卡缩小+偏移放到最下层
 *     ② 中层卡放大归位到顶层
 *     ③ 新底层加载新的图片
 *   参考"近大远小"：顶层 scale=1.0，底层 scale=0.82，偏移 16dp
 *
 * 【点击事件】
 *   整个自定义 View 被点击时，根据 currentIndex 找到当前的 MediaItem，
 *   回调给外部设置的 OnItemClickListener。外部根据 item.type 决定行为。
 *
 * 【数据来源】（在 MovieDetailActivity 中构建）
 *   - TYPE_POSTER: 海报   → imageUrl=movie.img,   targetUrl=movie.img（用于全屏预览）
 *   - TYPE_PHOTO:  剧照   → imageUrl=photos[i],   targetUrl=photos[i]
 *   - TYPE_VIDEO:  视频   → imageUrl=movie.img,   targetUrl=movie.vd（视频播放 URL）
 *   （视频没有独立封面图，暂时用海报图代替）
 *
 * 【外部使用方式】
 *   stackedMedia.setMediaItems(items);          // 设置数据
 *   stackedMedia.setOnItemClickListener(item -> {
 *       switch (item.type) {
 *           case TYPE_POSTER: showFullscreen(item.imageUrl); break;
 *           case TYPE_PHOTO:  showFullscreen(item.targetUrl); break;
 *           case TYPE_VIDEO:  playVideo(item.targetUrl); break;
 *       }
 *   });
 */
public class StackedMediaView extends FrameLayout {

    // ---- 媒体类型常量 ----
    public static final int TYPE_POSTER = 0;
    public static final int TYPE_PHOTO  = 1;
    public static final int TYPE_VIDEO  = 2;

    /** 自动轮播间隔（毫秒） */
    private static final long AUTO_CYCLE_MS = 3500L;

    // ---- 数据 ----
    /** 所有媒体项（海报 + 剧照 + 视频封面） */
    private final List<MediaItem> mediaItems = new ArrayList<>();

    // ---- UI ----
    /** 两张 ImageView 做双缓冲轮播 */
    private final ImageView cardA, cardB;
    /** true 表示当前显示的是 cardA，false 表示 cardB */
    private boolean showingA = true;
    /** 当前显示的是 mediaItems 中的第几项 */
    private int currentIndex = 0;
    /** 左下角类型标签，显示"海报"/"图集"/"视频" */
    private TextView labelView;

    // ---- 轮播控制 ----
    /** 定时切换的 Runnable */
    private Runnable cycleRunnable;
    /** 外部点击回调 */
    private OnItemClickListener itemClickListener;

    // ======================== 构造方法 ========================

    public StackedMediaView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        setBackgroundColor(0x00000000);  // 透明背景，让卡片阴影自然透出
        // 把 7dp 转成 px，用于圆角裁剪
        final float radius = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                7f, getResources().getDisplayMetrics());

        // 创建两张卡片（A 可见，B 隐藏备用）
        cardA = newCard(radius);
        cardB = newCard(radius);
        cardB.setAlpha(0f);  // B 初始透明
        addView(cardA);
        addView(cardB);

        // 左下角类型标签
        labelView = new TextView(context);
        labelView.setTextSize(11);
        labelView.setTextColor(0xFFFFFFFF);
        labelView.setBackgroundColor(0x99000000);  // 半透明黑底
        labelView.setPadding(12, 4, 12, 5);
        LayoutParams llp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        llp.gravity = Gravity.BOTTOM | Gravity.START;  // 左下角
        llp.setMargins(0, 0, 0, 8);
        addView(labelView, llp);
        labelView.setElevation(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                24f, getResources().getDisplayMetrics()));  // 比卡片 12dp 更高

        // 控件自身也裁剪为圆角
        setClipToOutline(true);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });

        // 整个控件被点击 → 回调当前项的点击事件
        setOnClickListener(v -> {
            if (itemClickListener != null && currentIndex < mediaItems.size()) {
                itemClickListener.onClick(mediaItems.get(currentIndex));
            }
        });
    }

    /**
     * 创建一张带圆角 + 阴影的卡片 ImageView
     * @param radius 圆角半径（px）
     */
    private ImageView newCard(float radius) {
        ImageView iv = new ImageView(getContext());
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        // 圆角裁剪
        iv.setClipToOutline(true);
        iv.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        // 阴影
        iv.setElevation(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                12f, getResources().getDisplayMetrics()));
        return iv;
    }

    // ======================== 公开 API ========================

    /**
     * 设置媒体数据。
     * 由外部（MovieDetailActivity）在 API 回调中调用。
     *
     * @param items 海报 + 剧照 + 视频封面列表
     */
    public void setMediaItems(List<MediaItem> items) {
        stopCycle();  // 先停掉旧的定时器
        mediaItems.clear();
        if (items != null) mediaItems.addAll(items);

        // 无数据 → 隐藏整个控件
        if (mediaItems.isEmpty()) {
            setVisibility(GONE);
            return;
        }
        setVisibility(VISIBLE);

        // 重置到第一张
        currentIndex = 0;
        showingA = true;
        loadCard(cardA, 0);
        cardA.setAlpha(1f);
        cardB.setAlpha(0f);

        // 只有多张时才显示标签 + 启动轮播
        labelView.setVisibility(mediaItems.size() > 1 ? VISIBLE : GONE);
        updateLabel();

        if (mediaItems.size() > 1) startCycle();
    }

    /** 设置点击回调 */
    public void setOnItemClickListener(OnItemClickListener l) { this.itemClickListener = l; }

    /** 控件从窗口移除时停止轮播，防止内存泄漏 */
    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopCycle();
    }

    // ======================== 轮播核心逻辑 ========================

    /**
     * 切换到下一张。
     *
     * 【如果你想改动画效果，改这里】
     *   当前是"淡入淡出"：旧卡 alpha 1→0，新卡 alpha 0→1。
     *   如果想改成"滑动"：给新卡设 translationX(200) 再 animate 回 0。
     *   如果想改成"缩放"：给新卡设 scaleX(0.8) 再 animate 回 1.0。
     */
    private void switchToNext() {
        if (mediaItems.size() <= 1) return;

        // ① 计算下一张索引（循环）
        int next = (currentIndex + 1) % mediaItems.size();

        // ② 确定谁是"旧卡"（当前可见）、谁是"新卡"（当前隐藏）
        ImageView outCard = showingA ? cardA : cardB;
        ImageView inCard  = showingA ? cardB : cardA;

        // ★ 先取消两张卡上所有正在运行的动画
        outCard.animate().cancel();
        inCard.animate().cancel();

        // ③ 给新卡加载图片，加载完再动画（用 post 等 Glide 就绪）
        loadCard(inCard, next);
        // 新卡明确设为透明起点
        inCard.setAlpha(0f);

        // ④ 旧卡淡出 (1→0)
        outCard.animate().alpha(0f).setDuration(500).setListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                outCard.setAlpha(0f);
            }
        });

        // ⑤ 新卡淡入 (0→1)，动画结束后显式锁定 alpha=1
        inCard.animate().alpha(1f).setDuration(500).setListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                inCard.setAlpha(1f);
            }
        });

        // ⑥ 状态更新
        showingA = !showingA;
        currentIndex = next;
        updateLabel();
    }

    /**
     * 用 Glide 加载图片到指定卡片。
     * dontAnimate() 避免 Glide 自带的渐变和我们的 alpha 动画冲突。
     */
    private void loadCard(ImageView card, int index) {
        if (index >= mediaItems.size()) return;
        String url = mediaItems.get(index).imageUrl;
        // 先清空旧图，防止淡入时显示上一轮的残留图片
        card.setImageDrawable(null);
        if (url != null && !url.isEmpty()) {
            Glide.with(getContext())
                    .load(url)
                    .dontAnimate()
                    .placeholder(android.R.color.darker_gray)
                    .into(card);
        }
    }

    /**
     * 更新左下角标签：根据当前 item.type 显示"海报"/"图集"/"视频"
     */
    private void updateLabel() {
        if (currentIndex >= mediaItems.size()) return;
        MediaItem item = mediaItems.get(currentIndex);
        switch (item.type) {
            case TYPE_PHOTO:  labelView.setText("图集"); break;
            case TYPE_VIDEO:  labelView.setText("视频"); break;
            default:          labelView.setText("海报"); break;
        }
    }

    /**
     * 启动自动轮播定时器。
     * 每隔 AUTO_CYCLE_MS（3.5 秒）调用一次 switchToNext()。
     *
     * 【如果想改轮播速度，改 AUTO_CYCLE_MS 常量】
     */
    private void startCycle() {
        stopCycle();  // 先清掉旧的，避免重复
        cycleRunnable = () -> {
            switchToNext();
            postDelayed(cycleRunnable, AUTO_CYCLE_MS);  // 递归调度下一次
        };
        postDelayed(cycleRunnable, AUTO_CYCLE_MS);      // 首次延迟执行
    }

    /**
     * 停止自动轮播。
     * 在 setMediaItems() 重置数据、控件移除窗口、用户触摸时调用。
     */
    private void stopCycle() {
        if (cycleRunnable != null) {
            removeCallbacks(cycleRunnable);
            cycleRunnable = null;
        }
    }

    // ======================== 数据模型 ========================

    /**
     * 单个媒体项。
     * 由 MovieDetailActivity 根据 API 返回的数据构建：
     *   - 海报：new MediaItem(TYPE_POSTER, posterUrl, posterUrl)
     *   - 剧照：new MediaItem(TYPE_PHOTO, photoUrl, photoUrl)
     *   - 视频：new MediaItem(TYPE_VIDEO, posterUrl, videoUrl)
     */
    public static class MediaItem {
        public final int type;         // TYPE_POSTER / TYPE_PHOTO / TYPE_VIDEO
        public final String imageUrl;  // 显示用的缩略图 URL
        public final String targetUrl; // 点击后跳转的目标（海报→大图, 视频→播放地址）

        public final List<String> photos;

        public MediaItem(int type, String imageUrl, String targetUrl, List<String> photos) {
            this.type = type;
            this.imageUrl = imageUrl;
            this.targetUrl = targetUrl;
            this.photos = photos;
        }
    }

    /**
     * 点击回调接口。
     * 在 MovieDetailActivity 中设置，根据 item.type 分发：
     *   - 海报/剧照 → showImageFullscreen(item.targetUrl)
     *   - 视频 → startActivity(Intent.ACTION_VIEW, Uri.parse(item.targetUrl))
     */
    public interface OnItemClickListener {
        void onClick(MediaItem item);
    }
}
