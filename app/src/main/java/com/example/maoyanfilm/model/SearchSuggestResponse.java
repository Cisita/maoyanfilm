package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 搜索建议 API 响应
 */
public class SearchSuggestResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("movies")
    private MovieSection movies;

    public boolean isSuccess() { return success; }
    public MovieSection getMovies() { return movies; }

    public static class MovieSection {
        @SerializedName("list")
        private List<MovieItem> list;

        @SerializedName("total")
        private int total;

        public List<MovieItem> getList() { return list; }
        public int getTotal() { return total; }
    }

    public static class MovieItem {
        @SerializedName("id")   private int id;
        @SerializedName("nm")   private String name;
        @SerializedName("enm")  private String enName;
        @SerializedName("img")  private String poster;
        @SerializedName("sc")   private double score;
        @SerializedName("cat")  private String category;
        @SerializedName("star") private String starring;
        @SerializedName("rt")   private String releaseDate;
        @SerializedName("dur")  private int duration;

        public int getId()          { return id; }
        public String getName()     { return name; }
        public String getEnName()   { return enName; }
        public String getPoster()   { return poster; }
        public double getScore()    { return score; }
        public String getCategory() { return category; }
        public String getStarring() { return starring; }
        public String getReleaseDate() { return releaseDate; }
        public int getDuration()    { return duration; }
    }
}
