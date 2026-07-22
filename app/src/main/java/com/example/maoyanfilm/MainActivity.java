package com.example.maoyanfilm;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.maoyanfilm.fragment.CinemaFragment;
import com.example.maoyanfilm.fragment.MineFragment;
import com.example.maoyanfilm.fragment.MovieFragment;
import com.example.maoyanfilm.fragment.ShowFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * ==================== 应用入口 ====================
 *
 * 底部导航：电影 / 影院 / 演出 / 我的（4 个 Tab）
 *
 * 【Fragment 切换策略】
 *   使用 FragmentTransaction.hide() / show() 而非 replace()，
 *   Fragment 实例只创建一次并缓存，切换时复用，避免重建开销。
 *
 * 【EdgeToEdge】
 *   内容延伸到状态栏和导航栏下方，通过 padding 适配避免遮挡。
 */
public class MainActivity extends AppCompatActivity {

    private static final int TAB_MOVIE  = 0;
    private static final int TAB_CINEMA = 1;
    private static final int TAB_SHOW   = 2;
    private static final int TAB_MINE   = 3;

    private BottomNavigationView bottomNav;
    private Fragment movieFragment, cinemaFragment, showFragment, mineFragment;
    private Fragment currentFragment;           // 当前展示的 Fragment

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        EdgeToEdge.enable(this);


        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_movie);
        switchToFragment(TAB_MOVIE);            // 默认显示电影首页

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if      (id == R.id.nav_movie)  switchToFragment(TAB_MOVIE);
            else if (id == R.id.nav_cinema) switchToFragment(TAB_CINEMA);
            else if (id == R.id.nav_show)   switchToFragment(TAB_SHOW);
            else if (id == R.id.nav_mine)   switchToFragment(TAB_MINE);
            return true;
        });
    }

    /** hide/show 策略切换 Fragment，避免重复创建 */
    private void switchToFragment(int tab) {
        Fragment target;
        switch (tab) {
            case TAB_CINEMA:
                if (cinemaFragment == null) cinemaFragment = new CinemaFragment();
                target = cinemaFragment;
                break;
            case TAB_SHOW:
                if (showFragment == null) showFragment = new ShowFragment();
                target = showFragment;
                break;
            case TAB_MINE:
                if (mineFragment == null) mineFragment = new MineFragment();
                target = mineFragment;
                break;
            default:
                if (movieFragment == null) movieFragment = new MovieFragment();
                target = movieFragment;
        }

        if (currentFragment == target) return;  // 已经在目标页，跳过

        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        if (currentFragment != null) ft.hide(currentFragment);  // 隐藏旧
        if (target.isAdded()) ft.show(target);                  // 显示已有的
        else ft.add(R.id.fragment_container, target);           // 首次添加
        ft.commit();

        currentFragment = target;
    }
}
