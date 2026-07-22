package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 热映电影列表 API 响应
 */
public class HotMovieResponse {

    @SerializedName("movieList")
    private List<MovieModel> movieList;

    @SerializedName("total")
    private int total;

    public List<MovieModel> getMovieList() { return movieList; }

    public void setMovieList(List<MovieModel> movieList) { this.movieList = movieList; }

    public int getTotal() { return total; }

    public void setTotal(int total) { this.total = total; }
}
