package com.example.maoyanfilm.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ==================== 搜索历史管理 ====================
 *
 * 基于 SharedPreferences 的轻量级历史存储。
 *
 * 【存储格式】
 *   关键词用 "|" 分隔存入单个 key。例如: "功夫|玩具总动员|蜘蛛侠"
 *
 * 【策略】
 *   - 最多 10 条（MAX_SIZE）
 *   - 新关键词自动去重并置顶（add 方法先 remove 再 add(0)）
 *   - 支持单条删除（remove）和清空（clear）
 *
 * 【使用方式】
 *   SearchHistoryHelper helper = new SearchHistoryHelper(context);
 *   helper.add("玩具总动员");   // 加入历史
 *   helper.getAll();             // 获取全部（按时间倒序）
 *   helper.remove("玩具总动员"); // 删除单条
 *   helper.clear();              // 清空
 */
public class SearchHistoryHelper {

    private static final String PREF_NAME = "maoyan_search_v2";   // 独立 SP 文件，避免键冲突
    private static final String KEY_HISTORY = "keywords";
    private static final int MAX_SIZE = 10;

    private final SharedPreferences prefs;

    public SearchHistoryHelper(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /** 获取全部历史（按时间倒序，最新在最前） */
    public List<String> getAll() {
        String raw = prefs.getString(KEY_HISTORY, "");
        if (raw.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split("\\|")));
    }

    /** 添加关键词：去重 + 置顶 + 截断到 MAX_SIZE */
    public void add(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return;
        keyword = keyword.trim();
        List<String> list = getAll();
        list.remove(keyword);                   // 去重：先删除旧的出现
        list.add(0, keyword);                   // 置顶：插入到列表头部
        if (list.size() > MAX_SIZE) {
            list = list.subList(0, MAX_SIZE);   // 截断
        }
        save(list);
    }

    /** 删除单条 */
    public void remove(String keyword) {
        List<String> list = getAll();
        list.remove(keyword);
        save(list);
    }

    /** 清空全部历史 */
    public void clear() {
        prefs.edit().remove(KEY_HISTORY).apply();
    }

    /** 将列表用 "|" 连接后写入 SharedPreferences */
    private void save(List<String> list) {
        prefs.edit().putString(KEY_HISTORY, String.join("|", list)).apply();
    }
}
