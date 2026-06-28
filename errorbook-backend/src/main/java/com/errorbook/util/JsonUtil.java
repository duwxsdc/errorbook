package com.errorbook.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.Collections;
import java.util.List;

/**
 * JSON 工具类（基于 fastjson2）
 * <p>统一封装 AI 返回 JSON 的解析，避免业务层直接依赖 fastjson2 API。</p>
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    /**
     * 对象转 JSON 字符串
     */
    public static String toJson(Object obj) {
        return obj == null ? null : JSON.toJSONString(obj);
    }

    /**
     * 解析为 JSONObject，失败返回 null
     */
    public static JSONObject parseObject(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return JSON.parseObject(text);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 解析为 JSONArray，失败返回空数组
     */
    public static JSONArray parseArray(String text) {
        if (text == null || text.isBlank()) {
            return new JSONArray();
        }
        try {
            return JSON.parseArray(text);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /**
     * 解析为指定类型对象
     */
    public static <T> T parse(String text, Class<T> clazz) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return JSON.parseObject(text, clazz);
    }

    /**
     * 解析为字符串列表
     */
    public static List<String> parseStringList(String text) {
        JSONArray arr = parseArray(text);
        if (arr.isEmpty()) {
            return Collections.emptyList();
        }
        return arr.toJavaList(String.class);
    }

    /**
     * 解析为指定类型的列表
     */
    public static <T> List<T> parseList(String text, Class<T> clazz) {
        JSONArray arr = parseArray(text);
        if (arr.isEmpty()) {
            return Collections.emptyList();
        }
        return arr.toJavaList(clazz);
    }

    /**
     * 安全提取 JSON 字段为字符串
     */
    public static String getStr(JSONObject obj, String key) {
        if (obj == null) {
            return null;
        }
        String v = obj.getString(key);
        return v == null ? null : v.trim();
    }
}
