package com.project.aceofbusiness.managers;

import com.project.aceofbusiness.models.User;
import com.project.aceofbusiness.utils.JsonUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class UserManager {
    private static final int NAMES_CHUNK = 100;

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
                            user.setEmail(JsonUtils.string(json, "email"));
                            user.setDisplayName(JsonUtils.string(json, "display_name"));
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

    public void loadDisplayNames(Collection<String> userIds, OnNamesLoadedListener listener) {
        List<String> ids = new ArrayList<>(new LinkedHashSet<>(userIds));
        Map<String, String> names = new HashMap<>();
        if (ids.isEmpty()) {
            listener.onNamesLoaded(names);
            return;
        }
        loadNamesChunk(ids, 0, names, listener);
    }

    private void loadNamesChunk(List<String> ids, int start, Map<String, String> names, OnNamesLoadedListener listener) {
        if (start >= ids.size()) {
            listener.onNamesLoaded(names);
            return;
        }
        int end = Math.min(start + NAMES_CHUNK, ids.size());
        SupabaseManager.getInstance().select(
                "profiles",
                "id=in.(" + String.join(",", ids.subList(start, end)) + ")&select=id,display_name",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject row = results.optJSONObject(i);
                            if (row == null) continue;
                            String name = JsonUtils.string(row, "display_name");
                            if (!name.isEmpty()) names.put(JsonUtils.string(row, "id"), name);
                        }
                        loadNamesChunk(ids, end, names, listener);
                    }

                    @Override
                    public void onError(String error) {
                        loadNamesChunk(ids, end, names, listener);
                    }
                }
        );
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

    public interface OnNamesLoadedListener {
        void onNamesLoaded(Map<String, String> namesById);
    }

    public interface OnUserLoadedListener {
        void onUserLoaded(User user);
        void onUserLoadFailed(String error);
    }
}
