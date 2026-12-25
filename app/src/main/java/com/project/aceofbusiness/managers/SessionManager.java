package com.project.aceofbusiness.managers;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager implements SupabaseManager.SessionListener {
    private static final String PREF_NAME = "ace_session";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_USER_ID = "user_id";

    private static SessionManager instance;
    private final SharedPreferences prefs;
    private Runnable expiredListener;

    private SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SupabaseManager.getInstance().setSessionListener(this);
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
    }

    public void setExpiredListener(Runnable listener) {
        this.expiredListener = listener;
    }

    public void saveSession(String userId, String accessToken, String refreshToken) {
        prefs.edit()
                .putString(KEY_USER_ID, userId)
                .putString(KEY_ACCESS_TOKEN, accessToken)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .apply();

        SupabaseManager.getInstance().setCurrentUserId(userId);
        SupabaseManager.getInstance().setAccessToken(accessToken);
        SupabaseManager.getInstance().setRefreshToken(refreshToken);
    }

    public void restoreSession() {
        String userId = prefs.getString(KEY_USER_ID, null);
        String accessToken = prefs.getString(KEY_ACCESS_TOKEN, null);
        if (userId == null || accessToken == null) return;

        SupabaseManager.getInstance().setCurrentUserId(userId);
        SupabaseManager.getInstance().setAccessToken(accessToken);
        SupabaseManager.getInstance().setRefreshToken(prefs.getString(KEY_REFRESH_TOKEN, null));
    }

    public void clearSession() {
        SupabaseManager.getInstance().setCurrentUserId(null);
        SupabaseManager.getInstance().setAccessToken(null);
        SupabaseManager.getInstance().setRefreshToken(null);
        UserManager.getInstance().clearCurrentUser();
        com.project.aceofbusiness.utils.AppCache.clear();
        prefs.edit().clear().apply();
    }

    public boolean hasSession() {
        return prefs.getString(KEY_ACCESS_TOKEN, null) != null;
    }

    @Override
    public void onSessionRefreshed(String accessToken, String refreshToken) {
        prefs.edit()
                .putString(KEY_ACCESS_TOKEN, accessToken)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .apply();
    }

    @Override
    public void onSessionExpired() {
        clearSession();
        if (expiredListener != null) expiredListener.run();
    }
}
