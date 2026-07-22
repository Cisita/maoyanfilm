package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 最受好评电影列表 API 响应
 */
public class TopRatedResponse {

    @SerializedName("title")
    private String title;

    @SerializedName("movieList")
    private List<TopRatedMovie> movieList;

    public String getTitle() { return title; }

    public List<TopRatedMovie> getMovieList() { return movieList; }
}
