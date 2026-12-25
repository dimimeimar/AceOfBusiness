package com.project.aceofbusiness.utils;

import org.json.JSONObject;

public final class JsonUtils {

    private JsonUtils() {
    }

    public static String string(JSONObject json, String key) {
        return string(json, key, "");
    }

    public static String string(JSONObject json, String key, String fallback) {
        return json.isNull(key) ? fallback : json.optString(key, fallback);
    }
}
