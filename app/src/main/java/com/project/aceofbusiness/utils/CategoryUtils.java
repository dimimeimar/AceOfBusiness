package com.project.aceofbusiness.utils;

import android.content.Context;
import android.content.res.Configuration;
import android.net.Uri;

import com.project.aceofbusiness.R;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CategoryUtils {
    private static final String[] LANGUAGES = {"en", "el", "de", "fr", "it", "es"};
    private static List<String[]> translations;

    private CategoryUtils() {
    }

    private static synchronized List<String[]> translations(Context context) {
        if (translations == null) {
            List<String[]> loaded = new ArrayList<>();
            for (String language : LANGUAGES) {
                Configuration config = new Configuration(context.getResources().getConfiguration());
                config.setLocale(new Locale(language));
                loaded.add(context.createConfigurationContext(config)
                        .getResources().getStringArray(R.array.categories));
            }
            translations = loaded;
        }
        return translations;
    }

    public static int resolveIndex(Context context, JSONObject business) {
        String text = JsonUtils.string(business, "category").trim();
        if (!text.isEmpty()) {
            for (String[] names : translations(context)) {
                for (int i = 0; i < names.length; i++) {
                    if (names[i].trim().equalsIgnoreCase(text)) return i;
                }
            }
        }
        return business.isNull("category_index") ? -1 : business.optInt("category_index", -1);
    }

    public static String label(Context context, int index, String fallback) {
        String[] names = context.getResources().getStringArray(R.array.categories);
        return index >= 0 && index < names.length ? names[index] : fallback;
    }

    public static String display(String category) {
        if (category == null || category.isEmpty()) return "";
        return category.substring(0, 1).toUpperCase(Locale.getDefault()) + category.substring(1);
    }

    public static String filterFor(Context context, int index) {
        List<String> values = new ArrayList<>();
        for (String[] names : translations(context)) {
            if (index < 0 || index >= names.length) continue;
            String value = Uri.encode("\"" + names[index] + "\"");
            if (!values.contains(value)) values.add(value);
        }
        return "or=(category_index.eq." + index + ",category.in.(" + String.join(",", values) + "))";
    }

    public static List<Integer> indexesMatching(Context context, String query) {
        List<Integer> matches = new ArrayList<>();
        String needle = query.toLowerCase(Locale.getDefault());
        String[] names = context.getResources().getStringArray(R.array.categories);
        for (int i = 0; i < names.length; i++) {
            if (names[i].toLowerCase(Locale.getDefault()).contains(needle)) matches.add(i);
        }
        return matches;
    }
}
