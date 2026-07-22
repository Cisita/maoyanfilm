package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 电影详情 API 响应
 */
public class MovieDetailResponse {

    @SerializedName("movie")
    private MovieDetail movie;

    @SerializedName("celebrities")
    private List<Celebrity> celebrities;


//    public List<String> getPhotos() { return photos; }

    public MovieDetail getMovie() { return movie; }
    public List<Celebrity> getCelebrities() { return celebrities; }

    // ========== 电影详情 ==========
    public static class MovieDetail {
        @SerializedName("nm") private String name;
        @SerializedName("enm") private String enName;
        @SerializedName("img") private String poster;
        @SerializedName("sc") private double score;
        @SerializedName("snum") private int showCount;
        @SerializedName("wish") private int wishCount;
        @SerializedName("star") private String starring;
        @SerializedName("rt") private String releaseDate;
        @SerializedName("dur") private int duration;
        @SerializedName("cat") private String category;
        @SerializedName("src") private String region;
        @SerializedName("fra") private String regions;
        @SerializedName("dir") private String director;
        @SerializedName("dra") private String synopsis;
        @SerializedName("vd") private String videoUrl;
        @SerializedName("videoImg") private String videoImage;
        @SerializedName("videoName") private String videoName;
        @SerializedName("ver") private String version;
        @SerializedName("pn") private int price;
        @SerializedName("pubDesc") private String pubDesc;
        @SerializedName("photos") private List<String> photos;

        public String getName()        { return name; }
        public String getEnName()      { return enName; }
        public String getPoster()      { return poster; }
        public String getPoster(int w, int h) {
            return poster != null ? poster.replace("w.h", w + "." + h) : null;
        }
        public double getScore()        { return score; }
        public boolean hasScore()       { return score > 0; }
        public int getWishCount()       { return wishCount; }
        public int getShowCount()       { return showCount; }
        public String getStarring()     { return starring; }
        public String getReleaseDate()  { return releaseDate; }
        public int getDuration()        { return duration; }
        public String getCategory()     { return category; }
        public String getRegion()       { return region; }
        public String getRegions()      { return regions; }
        public String getDirector()     { return director; }
        public String getSynopsis()     { return synopsis; }
        public String getVideoUrl()     { return videoUrl; }
        public String getVideoImage()     { return videoImage; }
        public String getVideoName()    { return videoName; }
        public String getVersion()      { return version; }
        public int getPrice()           { return price; }
        public String getPubDesc()      { return pubDesc; }

        public List<String> getPhotos()  {return photos;}

    }

    // ========== 演员/职员 ==========
    public static class Celebrity {
        @SerializedName("id") private int id;
        @SerializedName("cnm") private String name;
        @SerializedName("enm") private String enName;
        @SerializedName("desc") private String role;
        @SerializedName("avatar") private String avatar;

        public int getId()        { return id; }
        public String getName()   { return name; }
        public String getRole()   { return role; }
        public String getAvatar() { return avatar; }
    }
}
