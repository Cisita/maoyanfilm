package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;

/**
 * 最受好评电影条目（简化模型）
 */
public class TopRatedMovie {

    @SerializedName("movieId")
    private int movieId;

    @SerializedName("poster")
    private String poster;

    @SerializedName("score")
    private String score;       // API返回的是字符串，可能是空串

    @SerializedName("name")
    private String name;

    // ========== Getter ==========

    public int getMovieId() { return movieId; }

    public String getPoster() { return poster; }

    /**
     * 替换图片尺寸
     */
    public String getPoster(int width, int height) {
        if (poster == null) return null;
        return poster.replace("w.h", width + "." + height);
    }

    public String getScore() { return score; }

    /** 评分是否有效 */
    public boolean hasScore() {
        return score != null && !score.isEmpty();
    }

    public String getName() { return name; }
}
