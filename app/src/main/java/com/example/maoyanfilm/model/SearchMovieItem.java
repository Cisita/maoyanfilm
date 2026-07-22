package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;

/**
 * 电影搜索结果条目（/search/movies 返回数组元素）
 */
public class SearchMovieItem {

    @SerializedName("id")       private int id;
    @SerializedName("poster")   private String poster;
    @SerializedName("name")     private String name;
    @SerializedName("score")    private String score;   // API 返回字符串
    @SerializedName("ename")    private String enName;
    @SerializedName("catogary") private String category; // 注意 API 拼写是 catogary
    @SerializedName("release")  private String releaseDate;

    public int getId()          { return id; }
    public String getPoster()   { return poster; }
    public String getName()     { return name; }
    public String getScore()    { return score; }
    public boolean hasScore()   { return score != null && !score.isEmpty(); }
    public String getEnName()   { return enName; }
    public String getCategory() { return category; }
    public String getReleaseDate() { return releaseDate; }
}
