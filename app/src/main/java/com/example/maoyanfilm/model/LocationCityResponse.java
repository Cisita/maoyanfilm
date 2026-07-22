package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;

/**
 * GPS 定位 → 城市 API 响应
 */
public class LocationCityResponse {

    @SerializedName("data")
    private CityData data;

    public CityData getData() { return data; }

    public static class CityData {
        @SerializedName("id") private int id;
        @SerializedName("city") private String city;
        @SerializedName("lat") private double lat;
        @SerializedName("lng") private double lng;

        public int getId() { return id; }
        public String getCity() { return city; }
        public double getLat() { return lat; }
        public double getLng() { return lng; }
    }
}
