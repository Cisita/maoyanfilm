package com.example.maoyanfilm.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;

/**
 * 优化 NestedScrollView — 子 View（如 ViewPager2）横向滑动时不拦截
 */
public class BetterNestedScrollView extends NestedScrollView {

    private float startX, startY;
    private static final float SWIPE_THRESHOLD = 20f;

    public BetterNestedScrollView(@NonNull Context context) {
        this(context, null);
    }

    public BetterNestedScrollView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BetterNestedScrollView(@NonNull Context context, @Nullable AttributeSet attrs,
                                   int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getAction()) {
            case MotionEvent.ACTION_DOWN:
                startX = ev.getX();
                startY = ev.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = Math.abs(ev.getX() - startX);
                float dy = Math.abs(ev.getY() - startY);
                if (dx > dy && dx > SWIPE_THRESHOLD) return false;
                break;
        }
        return super.onInterceptTouchEvent(ev);
    }
}
