package com.example.maoyanfilm.network;

import com.example.maoyanfilm.model.CityResponse;
import com.example.maoyanfilm.model.ComingMovieResponse;
import com.example.maoyanfilm.model.HotMovieResponse;
import com.example.maoyanfilm.model.LocationCityResponse;
import com.example.maoyanfilm.model.MostExpectedResponse;
import com.example.maoyanfilm.model.MovieDetailResponse;
import com.example.maoyanfilm.model.SearchMovieItem;
import com.example.maoyanfilm.model.SearchSuggestResponse;
import com.example.maoyanfilm.model.TopRatedResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * 猫眼电影 API 接口定义
 * 基础地址：https://apis.netstart.cn/maoyan/
 */
public interface ApiService {

    /**
     * 获取正在热映的电影列表
     */
    @GET("index/movieOnInfoList")
    Call<HotMovieResponse> getHotMovies();

    /**
     * 获取即将上映的电影列表
     * @param ci    城市ID（默认 1）
     * @param limit 每页数量
     */
    @GET("index/comingList")
    Call<ComingMovieResponse> getComingMovies(
            @Query("ci") int cityId,
            @Query("limit") int limit
    );

    /**
     * 获取最受好评电影榜单
     */
    @GET("index/topRatedMovies")
    Call<TopRatedResponse> getTopRatedMovies();

    /**
     * 获取近期最受期待电影列表
     * @param ci     城市ID（默认 1）
     * @param limit  每页数量
     * @param offset 偏移量
     */
    @GET("index/mostExpected")
    Call<MostExpectedResponse> getMostExpectedMovies(
            @Query("ci") int cityId,
            @Query("limit") int limit,
            @Query("offset") int offset
    );

    /**
     * 获取城市列表
     */
    @GET("cities.json")
    Call<CityResponse> getCities();

    /**
     * 获取电影详情
     * @param movieId 电影ID
     */
    @GET("movie/detail")
    Call<MovieDetailResponse> getMovieDetail(@Query("movieId") int movieId);

    /**
     * 搜索建议（实时下拉）
     */
    @GET("search/suggest")
    Call<SearchSuggestResponse> getSearchSuggest(
            @Query("kw") String keyword,
            @Query("cityId") int cityId,
            @Query("stype") int stype
    );

    /**
     * 搜索电影（关键字 + 分页）
     * 返回格式是 JSON 数组
     */
    @GET("search/movies")
    Call<List<SearchMovieItem>> searchMovies(
            @Query("keyword") String keyword,
            @Query("ci") int cityId,
            @Query("offset") int offset,
            @Query("limit") int limit
    );

    /**
     * GPS 经纬度 → 当前城市
     */
    @GET("city/latlng")
    Call<LocationCityResponse> getCityByLocation(
            @Query("lat") double lat,
            @Query("lng") double lng
    );
}
