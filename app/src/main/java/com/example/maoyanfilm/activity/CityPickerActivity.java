package com.example.maoyanfilm.activity;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.maoyanfilm.Constants;
import com.example.maoyanfilm.R;
import com.example.maoyanfilm.model.CityResponse;
import com.example.maoyanfilm.model.LocationCityResponse;
import com.example.maoyanfilm.network.RetrofitClient;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 全屏城市选择页 — GPS定位 + 搜索 + 字母索引
 */
public class CityPickerActivity extends AppCompatActivity {

    private EditText etSearch;
    private TextView tvGps;
    private ChipGroup chipHotCities;
    private RecyclerView rvCities;
    private CityResponse cityData;
    private final List<CityItem> allItems = new ArrayList<>();
    private final List<CityItem> filteredItems = new ArrayList<>();
    private CityAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_city_picker);
        initview();


        findViewById(R.id.tv_back).setOnClickListener(v -> finish());
        tvGps.setOnClickListener(v -> requestLocation());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
                filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        loadCities();
    }

    private void initview() {
        etSearch = findViewById(R.id.et_search);
        tvGps = findViewById(R.id.tv_gps);
        chipHotCities = findViewById(R.id.chip_hot_cities);
        rvCities = findViewById(R.id.rv_cities);
        rvCities.setLayoutManager(new LinearLayoutManager(this));
    }

    // ======================== 加载城市 ========================

    private void loadCities() {
        RetrofitClient.getInstance().getApiService().getCities()
                .enqueue(new Callback<CityResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<CityResponse> c,
                                           @NonNull Response<CityResponse> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            cityData = r.body();
                            buildSortedItems();
                            setupHotCities();
                            setupLetterIndex();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<CityResponse> c,
                                          @NonNull Throwable t) {
                    }
                });
    }

    /**
     * 按拼音排序后构建分组列表 — 避免重复分组
     */
    private void buildSortedItems() {
        List<CityResponse.City> cities = cityData.getCities();
        if (cities == null) return;

        // 按拼音排序
        Collections.sort(cities, Comparator.comparing(
                c -> c.getPinyin() != null ? c.getPinyin() : ""));

        allItems.clear();
        String lastLetter = "";
        for (CityResponse.City c : cities) {
            String letter = firstLetter(c.getPinyin());
            if (!letter.equals(lastLetter)) {
                allItems.add(new CityItem(letter, true));
                lastLetter = letter;
            }
            allItems.add(new CityItem(c, false));
        }
        filteredItems.clear();
        filteredItems.addAll(allItems);

        adapter = new CityAdapter(filteredItems, city -> selectCity(city.getId(), city.getName()));
        rvCities.setAdapter(adapter);
    }

    private String firstLetter(String py) {
        if (py == null || py.isEmpty()) return "#";
        return py.substring(0, 1).toUpperCase();
    }

    // ======================== GPS 定位 ========================

    private static final int REQ_LOCATION = 100;

    private void requestLocation() {
        // 先检查运行时权限
        if (ContextCompat.checkSelfPermission(this,
                android.Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION},
                    REQ_LOCATION);
            return;
        }
        // 有权限 → 获取位置
        fetchLocation();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLocation();
            } else {
                tvGps.setText("📍 定位");
                Toast.makeText(this, "需要位置权限才能定位", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private LocationManager lm;
    private LocationListener locListener;

    private void fetchLocation() {
        tvGps.setText("定位中…");
        lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (lm == null) {
            onGpsUnavailable();
            return;
        }

        try {
            // 先查缓存（GPS 上次定位结果）
            Location loc = null;
            for (String p : lm.getAllProviders()) {
                try {
                    loc = lm.getLastKnownLocation(p);
                    if (loc != null) break;
                } catch (Exception ignored) {
                }
            }
            if (loc != null) {
                queryCityByLocation(loc.getLatitude(), loc.getLongitude());
                return;
            }

            // 找最佳 Provider
            Criteria criteria = new Criteria();
            criteria.setAccuracy(Criteria.NO_REQUIREMENT);
            String provider = lm.getBestProvider(criteria, true);
            if (provider == null) {
                onGpsUnavailable();
                return;
            }

            // 请求实时定位，5 秒超时
            android.os.Handler timeout = new android.os.Handler(Looper.getMainLooper());
            locListener = new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location l) {
                    timeout.removeCallbacksAndMessages(null);
                    lm.removeUpdates(this);
                    queryCityByLocation(l.getLatitude(), l.getLongitude());
                }
            };

            lm.requestLocationUpdates(provider, 0, 0, locListener, Looper.getMainLooper());

            timeout.postDelayed(() -> {
                lm.removeUpdates(locListener);
                locListener = null;
                if (tvGps.getText().toString().contains("定位中")) {
                    onGpsUnavailable();
                }
            }, 5_000);

        } catch (SecurityException e) {
            onGpsUnavailable();
        } catch (Exception e) {
            onGpsUnavailable();
        }
    }

    private void onGpsUnavailable() {
        tvGps.setText("📍 定位");
        Toast.makeText(this, "此设备不支持GPS定位，请手动选择城市", Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (lm != null && locListener != null) {
            try {
                lm.removeUpdates(locListener);
            } catch (Exception ignored) {
            }
        }
    }

    private void queryCityByLocation(double lat, double lng) {
        RetrofitClient.getInstance().getApiService().getCityByLocation(lat, lng)
                .enqueue(new Callback<LocationCityResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<LocationCityResponse> c,
                                           @NonNull Response<LocationCityResponse> r) {
                        if (r.isSuccessful() && r.body() != null && r.body().getData() != null) {
                            LocationCityResponse.CityData d = r.body().getData();
                            tvGps.setText("📍 " + d.getCity());
                            // 选中 GPS 定位到的城市并返回
                            selectCity(d.getId(), d.getCity());
                        } else {
                            showGpsError("API返回异常");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<LocationCityResponse> c,
                                          @NonNull Throwable t) {
                        showGpsError(t.getMessage() != null ? t.getMessage() : "网络请求失败");
                    }
                });
    }

    private void showGpsError(String msg) {
        tvGps.setText("📍 定位失败");
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    // ======================== 选中城市 → 返回 ========================

    private void selectCity(int cityId, String cityName) {
        Intent data = new Intent();
        data.putExtra(Constants.EXTRA_CITY_ID, cityId);
        data.putExtra(Constants.EXTRA_CITY_NAME, cityName);
        setResult(RESULT_OK, data);
        finish();
    }

    // ======================== 搜索 ========================

    private void filter(String keyword) {
        filteredItems.clear();
        if (keyword.isEmpty()) {
            filteredItems.addAll(allItems);
        } else {
            String kw = keyword.toLowerCase();
            for (CityItem item : allItems) {
                if (item.isSection) continue;
                if (item.city.getName().contains(kw)
                        || item.city.getPinyin().toLowerCase().contains(kw)) {
                    filteredItems.add(item);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    // ======================== 热门城市 ========================

    private void setupHotCities() {
        chipHotCities.removeAllViews();
        List<String> hot = cityData.getHotCities();
        if (hot == null) return;

        for (String name : hot) {
            Chip chip = new Chip(this);
            chip.setText(name);
            chip.setClickable(true);
            chip.setCheckable(false);
            chip.setTextSize(13);
            chip.setChipBackgroundColorResource(R.color.bg_gray);
            chip.setOnClickListener(v -> {
                CityResponse.City c = findCity(name);
                if (c != null) selectCity(c.getId(), c.getName());
            });
            chipHotCities.addView(chip);
        }
    }

    /**
     * 右侧字母索引栏
     */
    private void setupLetterIndex() {
        LinearLayout container = findViewById(R.id.ll_letter_index);
        if (container == null) return;

        Set<String> letters = new LinkedHashSet<>();
        for (CityItem item : allItems) {
            if (item.isSection && item.sectionLetter != null) letters.add(item.sectionLetter);
        }

        for (String letter : letters) {
            TextView tv = new TextView(this);
            tv.setText(letter);
            tv.setTextSize(11);
            tv.setTextColor(ContextCompat.getColor(this, R.color.maoyan_red));
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setPadding(2, 2, 2, 2);
            tv.setOnClickListener(v -> scrollToLetter(letter));
            container.addView(tv);
        }
    }

    private void scrollToLetter(String letter) {
        int pos = 0;
        for (CityItem item : filteredItems) {
            if (item.isSection && letter.equals(item.sectionLetter)) {
                ((LinearLayoutManager) rvCities.getLayoutManager())
                        .scrollToPositionWithOffset(pos, 0);
                return;
            }
            pos++;
        }
    }

    private CityResponse.City findCity(String name) {
        if (cityData == null || cityData.getCities() == null) return null;
        for (CityResponse.City c : cityData.getCities()) {
            if (name.equals(c.getName())) return c;
        }
        return null;
    }

    // ======================== 内部类 ========================

    private static class CityItem {
        final String sectionLetter;
        final CityResponse.City city;
        final boolean isSection;

        CityItem(String letter, boolean isSection) {
            this.sectionLetter = letter;
            this.city = null;
            this.isSection = isSection;
        }

        CityItem(CityResponse.City city, boolean isSection) {
            this.sectionLetter = null;
            this.city = city;
            this.isSection = isSection;
        }
    }

    private static class CityAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int TYPE_SECTION = 0, TYPE_CITY = 1;
        private final List<CityItem> items;
        private final OnCityClick click;

        interface OnCityClick {
            void onClick(CityResponse.City city);
        }

        CityAdapter(List<CityItem> items, OnCityClick click) {
            this.items = items;
            this.click = click;
        }

        @Override
        public int getItemViewType(int pos) {
            return items.get(pos).isSection ? TYPE_SECTION : TYPE_CITY;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int type) {
            if (type == TYPE_SECTION) {
                return new SectionVH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_city_section, p, false));
            }
            return new CityVH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_city, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
            CityItem item = items.get(pos);
            if (item.isSection) {
                ((SectionVH) h).tv.setText(item.sectionLetter);
            } else {
                CityVH vh = (CityVH) h;
                vh.tv.setText(item.city.getName());
                vh.tv.setOnClickListener(v -> click.onClick(item.city));
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class SectionVH extends RecyclerView.ViewHolder {
            TextView tv;

            SectionVH(@NonNull View v) {
                super(v);
                tv = v.findViewById(R.id.tv_section);
            }
        }

        static class CityVH extends RecyclerView.ViewHolder {
            TextView tv;

            CityVH(@NonNull View v) {
                super(v);
                tv = v.findViewById(R.id.tv_city_name);
            }
        }
    }
}
