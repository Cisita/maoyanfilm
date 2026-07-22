package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 城市列表 API 响应
 */
public class CityResponse {

    @SerializedName("hot")
    private List<String> hotCities;       // 热门城市名称列表

    @SerializedName("cts")
    private List<City> cities;            // 全部城市列表

    public List<String> getHotCities() { return hotCities; }

    public List<City> getCities() { return cities; }

    /**
     * 城市实体
     */
    public static class City {
        @SerializedName("id")
        private int id;

        @SerializedName("nm")
        private String name;

        @SerializedName("py")
        private String pinyin;

        public int getId() { return id; }
        public String getName() { return name; }
        public String getPinyin() { return pinyin; }
    }
}
