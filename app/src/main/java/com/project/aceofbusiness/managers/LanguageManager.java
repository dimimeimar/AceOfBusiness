package com.project.aceofbusiness.managers;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.project.aceofbusiness.utils.AppCache;

import java.util.Locale;

public class LanguageManager {
    public static final String DEVICE_LANGUAGE = "";

    private static final String OLD_PREFS_NAME = "LanguagePrefs";
    private static final String OLD_KEY_LANGUAGE = "selected_language";

    private static String lastLanguage;

    private LanguageManager() {
    }

    public static void setLanguage(String languageCode) {
        AppCache.clear();
        AppCompatDelegate.setApplicationLocales(languageCode.equals(DEVICE_LANGUAGE)
                ? LocaleListCompat.getEmptyLocaleList()
                : LocaleListCompat.forLanguageTags(languageCode));
    }

    public static String getSelectedLanguage() {
        LocaleListCompat selected = AppCompatDelegate.getApplicationLocales();
        Locale locale = selected.isEmpty() ? null : selected.get(0);
        return locale != null ? locale.getLanguage() : DEVICE_LANGUAGE;
    }

    public static String getDisplayedLanguage(Context context) {
        return context.getResources().getConfiguration().getLocales().get(0).getLanguage();
    }

    public static void onActivityCreated(Context context) {
        migrateOldSelection(context);

        Locale current = context.getResources().getConfiguration().getLocales().get(0);
        Locale.setDefault(current);
        if (lastLanguage != null && !lastLanguage.equals(current.getLanguage())) AppCache.clear();
        lastLanguage = current.getLanguage();
    }

    private static void migrateOldSelection(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(OLD_PREFS_NAME, Context.MODE_PRIVATE);
        String language = prefs.getString(OLD_KEY_LANGUAGE, null);
        if (language == null) return;
        prefs.edit().clear().apply();
        setLanguage(language);
    }
}
