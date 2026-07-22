package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;

/**
 * 电影数据模型 —— 只读，字段由 Gson 反射注入
 */
public class MovieModel {

    @SerializedName("id")          private int id;
    @SerializedName("nm")          private String name;
    @SerializedName("img")         private String posterUrl;
    @SerializedName("sc")          private double score;
    @SerializedName("star")        private String starring;
    @SerializedName("rt")          private String releaseDate;
    @SerializedName("wish")        private int wishCount;
    @SerializedName("showInfo")    private String showInfo;
    @SerializedName("comingTitle") private String comingTitle;
    @SerializedName("version")     private String version;

    // ========== Getter ==========
    public int getId()             { return id; }
    public String getName()        { return name; }
    public double getScore()       { return score; }
    public String getStarring()    { return starring; }
    public String getReleaseDate() { return releaseDate; }
    public int getWishCount()      { return wishCount; }
    public String getShowInfo()    { return showInfo; }
    public String getComingTitle() { return comingTitle; }
    public String getVersion()     { return version; }

    /** 海报地址 — 将 w.h 替换为指定宽高 */
    public String getPosterUrl(int width, int height) {
        if (posterUrl == null) return null;
        return posterUrl.replace("w.h", width + "." + height);
    }
}
