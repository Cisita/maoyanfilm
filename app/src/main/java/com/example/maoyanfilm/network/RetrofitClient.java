package com.example.maoyanfilm.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * ==================== Retrofit 网络客户端 ====================
 *
 * 【Holder 模式单例】
 *   JVM 类加载机制保证 INSTANCE 只初始化一次，无需 synchronized。
 *
 * 【配置】
 *   - baseUrl: https://apis.netstart.cn/maoyan/
 *   - 超时：15s 连接/读取/写入
 *   - User-Agent 头：MaoYanFilm/1.0 (Android)
 *   - BODY 级别日志拦截器（调试用）
 */
public class RetrofitClient {

    private static final String BASE_URL = "https://apis.netstart.cn/maoyan/";

    private final ApiService apiService;

    private RetrofitClient() {
        HttpLoggingInterceptor logInterceptor = new HttpLoggingInterceptor();
        logInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(logInterceptor)
                .addInterceptor(chain -> chain.proceed(
                        chain.request().newBuilder()
                                .header("User-Agent", "MaoYanFilm/1.0 (Android)")
                                .build()))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();

        apiService = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())   // JSON → Java 对象
                .build()
                .create(ApiService.class);
    }

    private static final class Holder {
        static final RetrofitClient INSTANCE = new RetrofitClient();
    }

    public static RetrofitClient getInstance() { return Holder.INSTANCE; }

    public ApiService getApiService() { return apiService; }
}
