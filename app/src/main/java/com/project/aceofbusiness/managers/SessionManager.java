package com.project.aceofbusiness.managers;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "ace_session";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_USER_ID = "user_id";

    private static SessionManager instance;
    private final SharedPreferences prefs;

    private SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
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

        String refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null);
        if (refreshToken != null) {
            SupabaseManager.getInstance().setRefreshToken(refreshToken);
        }
        if (userId != null && accessToken != null) {
            SupabaseManager.getInstance().setCurrentUserId(userId);
            SupabaseManager.getInstance().setAccessToken(accessToken);
        }

    }

    public void clearSession() {
        prefs.edit().clear().apply();
        SupabaseManager.getInstance().setCurrentUserId(null);
        SupabaseManager.getInstance().setAccessToken(null);
        UserManager.getInstance().clearCurrentUser();
    }

    public void refreshSession(SimpleCallback callback) {
        String refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null);
        if (refreshToken == null) {
            callback.onError("No refresh token");
            return;
        }
        SupabaseManager.getInstance().refreshToken(refreshToken, new SupabaseManager.AuthCallback() {
            @Override
            public void onSuccess(String userId, String accessToken, String refreshToken) {
                saveSession(userId, accessToken, refreshToken);
                callback.onSuccess();
            }
            @Override
            public void onError(String error) {
                clearSession();
                callback.onError(error);
            }
        });
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String error);
    }

    public boolean hasSession() {
        return prefs.getString(KEY_ACCESS_TOKEN, null) != null;
    }
}
