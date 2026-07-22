package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 待映电影列表 API 响应
 */
public class ComingMovieResponse {

    @SerializedName("coming")
    private List<MovieModel> coming;

    @SerializedName("movieIds")
    private List<Integer> movieIds;

    public List<MovieModel> getComing() { return coming; }

    public void setComing(List<MovieModel> coming) { this.coming = coming; }

    public List<Integer> getMovieIds() { return movieIds; }

    public void setMovieIds(List<Integer> movieIds) { this.movieIds = movieIds; }
}
