package com.example.maoyanfilm.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 近期最受期待电影 API 响应（带分页）
 */
public class MostExpectedResponse {

    @SerializedName("coming")
    private List<MovieModel> coming;

    @SerializedName("paging")
    private Paging paging;

    public List<MovieModel> getComing() { return coming; }

    public Paging getPaging() { return paging; }

    public static class Paging {
        @SerializedName("hasMore")
        private boolean hasMore;

        @SerializedName("limit")
        private int limit;

        @SerializedName("offset")
        private int offset;

        @SerializedName("total")
        private int total;

        public boolean isHasMore() { return hasMore; }
        public int getTotal() { return total; }
    }
}
