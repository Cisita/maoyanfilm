package com.example.maoyanfilm.activity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.example.maoyanfilm.R;

import java.util.ArrayList;
import java.util.List;

/**
 * 图集浏览 — ViewPager2 左右滑动查看全部剧照
 */
public class PhotoGalleryActivity extends AppCompatActivity {

    private ViewPager2 vpPhotos;
    private TextView tvIndicator;
    private List<String> photoUrls = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_gallery);

        vpPhotos = findViewById(R.id.vp_photos);
        tvIndicator = findViewById(R.id.tv_page_indicator);
        findViewById(R.id.tv_close).setOnClickListener(v -> finish());

        String[] urls = getIntent().getStringArrayExtra("photo_urls");
        int position = getIntent().getIntExtra("position", 0);
        if (urls != null) {
            for (String u : urls) photoUrls.add(u);
        }

        PhotoAdapter adapter = new PhotoAdapter(photoUrls);
        vpPhotos.setAdapter(adapter);
        vpPhotos.setCurrentItem(position, false);

        if (photoUrls.size() > 1) {
            tvIndicator.setText("1 / " + photoUrls.size());
            vpPhotos.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override public void onPageSelected(int pos) {
                    tvIndicator.setText((pos + 1) + " / " + photoUrls.size());
                }
            });
        } else {
            tvIndicator.setVisibility(View.GONE);
        }
    }

    private static class PhotoAdapter extends RecyclerView.Adapter<PhotoAdapter.VH> {
        private final List<String> urls;
        PhotoAdapter(List<String> urls) { this.urls = urls; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            ImageView iv = new ImageView(p.getContext());
            iv.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            return new VH(iv);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Glide.with(h.iv).load(urls.get(pos)).into(h.iv);
        }

        @Override public int getItemCount() { return urls.size(); }

        static class VH extends RecyclerView.ViewHolder {
            ImageView iv;
            VH(@NonNull View v) { super(v); iv = (ImageView) v; }
        }
    }
}
