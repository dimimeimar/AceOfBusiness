package com.project.aceofbusiness.managers;

import com.project.aceofbusiness.models.User;

import org.json.JSONArray;
import org.json.JSONObject;

public class UserManager {
    private static UserManager instance;
    private User currentUser;

    private UserManager() {}

    public static UserManager getInstance() {
        if (instance == null) {
            instance = new UserManager();
        }
        return instance;
    }

    public void loadCurrentUser(OnUserLoadedListener listener) {
        String userId = SupabaseManager.getInstance().getCurrentUserId();
        if (userId == null) {
            listener.onUserLoadFailed("No authenticated user");
            return;
        }

        SupabaseManager.getInstance().select(
                "users",
                "id=eq." + userId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) {
                            listener.onUserLoadFailed("User not found");
                            return;
                        }
                        try {
                            JSONObject json = results.getJSONObject(0);
                            User user = new User();
                            user.setEmail(json.optString("email"));
                            user.setDisplayName(json.optString("display_name"));
                            user.setBusinessAccount(json.optBoolean("is_business_account", false));
                            currentUser = user;
                            listener.onUserLoaded(currentUser);
                        } catch (Exception e) {
                            listener.onUserLoadFailed("Parse error: " + e.getMessage());
                        }
                    }

                    @Override
                    public void onError(String error) {
                        listener.onUserLoadFailed(error);
                    }
                }
        );
    }

    public void createUserProfile(String userId, String email, String displayName, boolean isBusinessAccount, OnUserLoadedListener listener) {
        try {
            JSONObject data = new JSONObject();
            data.put("id", userId);
            data.put("email", email);
            data.put("display_name", displayName);
            data.put("is_business_account", isBusinessAccount);

            SupabaseManager.getInstance().insert(
                    "users",
                    data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            User user = new User();
                            user.setEmail(email);
                            user.setDisplayName(displayName);
                            user.setBusinessAccount(isBusinessAccount);
                            currentUser = user;
                            listener.onUserLoaded(currentUser);
                        }

                        @Override
                        public void onError(String error) {
                            listener.onUserLoadFailed(error);
                        }
                    }
            );
        } catch (Exception e) {
            listener.onUserLoadFailed(e.getMessage());
        }
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public boolean isBusinessAccount() {
        return currentUser != null && currentUser.isBusinessAccount();
    }

    public String getCurrentUserId() {
        return SupabaseManager.getInstance().getCurrentUserId();
    }

    public void clearCurrentUser() {
        currentUser = null;
    }

    public interface OnUserLoadedListener {
        void onUserLoaded(User user);
        void onUserLoadFailed(String error);
    }
}