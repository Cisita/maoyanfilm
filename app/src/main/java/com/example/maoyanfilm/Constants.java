package com.example.maoyanfilm;

/**
 * 全局常量 —— Intent Key、配置等
 */
public final class Constants {

    private Constants() {}

    // ========== Intent Extra Keys ==========
    public static final String EXTRA_MOVIE_ID      = "movie_id";
    public static final String EXTRA_MOVIE_NAME    = "movie_name";
    public static final String EXTRA_MOVIE_POSTER  = "movie_poster";
    public static final String EXTRA_MOVIE_SCORE   = "movie_score";
    public static final String EXTRA_MOVIE_STAR    = "movie_starring";
    public static final String EXTRA_MOVIE_RELEASE = "movie_release";
    public static final String EXTRA_LIST_TYPE     = "type";
    public static final String EXTRA_CITY_ID       = "city_id";
    public static final String EXTRA_CITY_NAME     = "city_name";

    public static final String LIST_HOT      = "hot";
    public static final String LIST_COMING   = "coming";
    public static final String LIST_EXPECTED = "expected";
}
