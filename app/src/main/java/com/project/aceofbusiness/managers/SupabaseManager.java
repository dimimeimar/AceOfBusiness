package com.project.aceofbusiness.managers;

import android.graphics.Bitmap;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class SupabaseManager {
    private static final String TAG = "SupabaseManager";
    private static SupabaseManager instance;

    private static final String SUPABASE_URL = "https://ycoylrscbbnrmbgrsjtg.supabase.co";
    private static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inljb3lscnNjYmJucm1iZ3JzanRnIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQyMjk3NDQsImV4cCI6MjA3OTgwNTc0NH0.6Bov95gMAmxtq2_jPBM-wQWVOv9Mo1q1DrkpURpADbc";
    private static final String BUCKET_NAME = "business-posts";

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final MediaType JPEG = MediaType.parse("image/jpeg");

    private final OkHttpClient client;
    private String accessToken = null;
    private String currentUserId = null;
    private String refreshToken = null;

    private SupabaseManager() {
        client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public static SupabaseManager getInstance() {
        if (instance == null) {
            instance = new SupabaseManager();
        }
        return instance;
    }

    public void setAccessToken(String token) {
        this.accessToken = token;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setRefreshToken(String token) {
        this.refreshToken = token;
    }

    public void setCurrentUserId(String userId) {
        this.currentUserId = userId;
    }

    public String getCurrentUserId() {
        return currentUserId;
    }

    public boolean isAuthenticated() {
        return accessToken != null;
    }

    private String authHeader() {
        if (accessToken != null) {
            return "Bearer " + accessToken;
        }
        return "Bearer " + SUPABASE_ANON_KEY;
    }

    // ─────────────────────────────────────────
    // AUTH
    // ─────────────────────────────────────────

    public void signUp(String email, String password, String displayName, AuthCallback callback) {
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email);
                body.put("password", password);
                JSONObject metadata = new JSONObject();
                metadata.put("display_name", displayName);
                body.put("data", metadata);

                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/auth/v1/signup")
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Content-Type", "application/json")
                        .post(RequestBody.create(body.toString(), JSON))
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        String responseBody = response.body().string();
                        try {
                            JSONObject json = new JSONObject(responseBody);
                            if (response.isSuccessful()) {
                                String token = json.getString("access_token");
                                String refresh = json.optString("refresh_token", "");
                                String userId = json.getJSONObject("user").getString("id");
                                accessToken = token;
                                currentUserId = userId;
                                callback.onSuccess(userId, token, refresh);
                            } else {
                                String msg = json.optString("msg", json.optString("message", "Sign up failed"));
                                callback.onError(msg);
                            }
                        } catch (Exception e) {
                            callback.onError("Parse error: " + e.getMessage());
                        }
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public void signIn(String email, String password, AuthCallback callback) {
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email);
                body.put("password", password);

                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/auth/v1/token?grant_type=password")
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Content-Type", "application/json")
                        .post(RequestBody.create(body.toString(), JSON))
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        String responseBody = response.body().string();
                        try {
                            JSONObject json = new JSONObject(responseBody);
                            if (response.isSuccessful()) {
                                String token = json.getString("access_token");
                                String refresh = json.optString("refresh_token", "");
                                String userId = json.getJSONObject("user").getString("id");
                                accessToken = token;
                                currentUserId = userId;
                                callback.onSuccess(userId, token, refresh);
                            } else {
                                String msg = json.optString("error_description", json.optString("msg", "Sign in failed"));
                                callback.onError(msg);
                            }
                        } catch (Exception e) {
                            callback.onError("Parse error: " + e.getMessage());
                        }
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public void signOut(SimpleCallback callback) {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/auth/v1/logout")
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", authHeader())
                        .post(RequestBody.create("", JSON))
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        accessToken = null;
                        currentUserId = null;
                        callback.onSuccess();
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public void refreshToken(String refreshToken, AuthCallback callback) {
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("refresh_token", refreshToken);

                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/auth/v1/token?grant_type=refresh_token")
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Content-Type", "application/json")
                        .post(RequestBody.create(body.toString(), JSON))
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        String responseBody = response.body().string();
                        try {
                            JSONObject json = new JSONObject(responseBody);
                            if (response.isSuccessful()) {
                                String token = json.getString("access_token");
                                String newRefresh = json.optString("refresh_token", refreshToken);
                                String userId = json.getJSONObject("user").getString("id");
                                accessToken = token;
                                currentUserId = userId;
                                callback.onSuccess(userId, token, newRefresh);
                            } else {
                                callback.onError("Token refresh failed");
                            }
                        } catch (Exception e) {
                            callback.onError("Parse error: " + e.getMessage());
                        }
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    // ─────────────────────────────────────────
    // DATABASE
    // ─────────────────────────────────────────

    public void insert(String table, JSONObject data, DbCallback callback) {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/rest/v1/" + table)
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", authHeader())
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Prefer", "return=representation")
                        .post(RequestBody.create(data.toString(), JSON))
                        .build();

                executeDbCall(request, callback);
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public void update(String table, String filter, JSONObject data, DbCallback callback) {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/rest/v1/" + table + "?" + filter)
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", authHeader())
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Prefer", "return=representation")
                        .patch(RequestBody.create(data.toString(), JSON))
                        .build();

                executeDbCall(request, callback);
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public void delete(String table, String filter, SimpleCallback callback) {
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/rest/v1/" + table + "?" + filter)
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", authHeader())
                        .delete()
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        if (response.isSuccessful()) {
                            callback.onSuccess();
                        } else {
                            callback.onError("Delete failed: " + response.code());
                        }
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public void select(String table, String query, SelectCallback callback) {
        select(table, query, callback, true);
    }

    public void deleteAccount(SimpleCallback callback) {
        new Thread(() -> {
            try {
                String uid = currentUserId;
                Set<String> files = new HashSet<>();
                String marker = "/storage/v1/object/public/" + BUCKET_NAME + "/";

                collectFiles(fetchArray("businesses?owner_id=eq." + uid + "&select=*"), marker, files);

                JSONArray posts = fetchArray("posts?owner_id=eq." + uid + "&select=id,image_url,thumbnail_url");
                collectFiles(posts, marker, files);

                if (posts.length() > 0) {
                    StringBuilder ids = new StringBuilder();
                    for (int i = 0; i < posts.length(); i++) {
                        if (i > 0) ids.append(",");
                        ids.append(posts.getJSONObject(i).getString("id"));
                    }
                    collectFiles(fetchArray("post_images?post_id=in.(" + ids + ")&select=image_url,thumbnail_url"), marker, files);
                }

                for (String file : files) {
                    Request deleteRequest = new Request.Builder()
                            .url(SUPABASE_URL + "/storage/v1/object/" + BUCKET_NAME + "/" + file)
                            .addHeader("apikey", SUPABASE_ANON_KEY)
                            .addHeader("Authorization", authHeader())
                            .delete()
                            .build();
                    try (Response r = client.newCall(deleteRequest).execute()) {
                    }
                }

                Request rpcRequest = new Request.Builder()
                        .url(SUPABASE_URL + "/rest/v1/rpc/delete_my_account")
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", authHeader())
                        .addHeader("Content-Type", "application/json")
                        .post(RequestBody.create("{}", JSON))
                        .build();

                try (Response r = client.newCall(rpcRequest).execute()) {
                    if (r.isSuccessful()) {
                        callback.onSuccess();
                    } else {
                        callback.onError("Delete failed: " + r.code());
                    }
                }
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    private JSONArray fetchArray(String path) throws Exception {
        Request request = new Request.Builder()
                .url(SUPABASE_URL + "/rest/v1/" + path)
                .addHeader("apikey", SUPABASE_ANON_KEY)
                .addHeader("Authorization", authHeader())
                .get()
                .build();
        try (Response r = client.newCall(request).execute()) {
            String body = r.body().string();
            if (!r.isSuccessful()) throw new IOException("Fetch failed: " + r.code());
            return new JSONArray(body);
        }
    }

    private void collectFiles(JSONArray rows, String marker, Set<String> files) {
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) continue;
            Iterator<String> keys = row.keys();
            while (keys.hasNext()) {
                Object value = row.opt(keys.next());
                if (value instanceof String) {
                    String text = (String) value;
                    int index = text.indexOf(marker);
                    if (index >= 0) files.add(text.substring(index + marker.length()));
                }
            }
        }
    }

    private void select(String table, String query, SelectCallback callback, boolean retryOnExpired) {
        new Thread(() -> {
            try {
                String url = SUPABASE_URL + "/rest/v1/" + table + "?" + query;
                android.util.Log.d("SupabaseSelect", "URL: " + url);
                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/rest/v1/" + table + "?" + query)
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", authHeader())
                        .addHeader("Accept", "application/json")
                        .get()
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        String responseBody = response.body().string();
                        android.util.Log.d("SupabaseSelect", "Code: " + response.code() + " Body: " + responseBody);
                        try {
                            if (response.isSuccessful()) {
                                JSONArray result = new JSONArray(responseBody);
                                callback.onSuccess(result);
                            } else if (response.code() == 401 && retryOnExpired && refreshToken != null) {
                                response.close();
                                refreshAndRetrySelect(table, query, callback);
                            } else {
                                JSONObject err = new JSONObject(responseBody);
                                callback.onError(err.optString("message", "Query failed"));
                            }
                        } catch (Exception e) {
                            callback.onError("Parse error: " + e.getMessage());
                        }
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    private void refreshAndRetrySelect(String table, String query, SelectCallback callback) {
        refreshToken(refreshToken, new AuthCallback() {
            @Override
            public void onSuccess(String userId, String newAccessToken, String newRefreshToken) {
                select(table, query, callback, false);
            }

            @Override
            public void onError(String error) {
                callback.onError("Session expired. Please login again.");
            }
        });
    }

    private void executeDbCall(Request request, DbCallback callback) {
        new Thread(() -> {
            try {
                Response response = client.newCall(request).execute();
                String responseBody = response.body().string();
                if (response.isSuccessful()) {
                    android.util.Log.d("Supabase", "Response: " + responseBody);
                    if (responseBody.startsWith("[")) {
                        JSONArray arr = new JSONArray(responseBody);
                        callback.onSuccess(arr.length() > 0 ? arr.getJSONObject(0) : new JSONObject());
                    } else if (responseBody.startsWith("{")) {
                        callback.onSuccess(new JSONObject(responseBody));
                    } else {
                        callback.onSuccess(new JSONObject());
                    }
                } else {
                    JSONObject err = new JSONObject(responseBody);
                    callback.onError(err.optString("message", "Operation failed: " + response.code()));
                }
                response.close();
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    // ─────────────────────────────────────────
    // STORAGE
    // ─────────────────────────────────────────

    public void uploadImage(Bitmap bitmap, String fileName, UploadCallback callback) {
        new Thread(() -> {
            try {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
                byte[] imageBytes = baos.toByteArray();

                String uploadUrl = SUPABASE_URL + "/storage/v1/object/" + BUCKET_NAME + "/" + fileName;

                Request request = new Request.Builder()
                        .url(uploadUrl)
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", authHeader())
                        .addHeader("Content-Type", "image/jpeg")
                        .post(RequestBody.create(imageBytes, JPEG))
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        if (response.isSuccessful()) {
                            String publicUrl = SUPABASE_URL + "/storage/v1/object/public/" +
                                    BUCKET_NAME + "/" + fileName;
                            callback.onSuccess(publicUrl);
                        } else {
                            callback.onError("Upload failed: " + response.code() + " - " + response.message());
                        }
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public void deleteImage(String fileName, SimpleCallback callback) {
        new Thread(() -> {
            try {
                String deleteUrl = SUPABASE_URL + "/storage/v1/object/" + BUCKET_NAME + "/" + fileName;

                Request request = new Request.Builder()
                        .url(deleteUrl)
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", authHeader())
                        .delete()
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        if (response.isSuccessful()) {
                            callback.onSuccess();
                        } else {
                            callback.onError("Delete failed: " + response.code());
                        }
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    // ─────────────────────────────────────────
    // CALLBACKS
    // ─────────────────────────────────────────

    public interface AuthCallback {
        void onSuccess(String userId, String accessToken, String refreshToken);
        void onError(String error);
    }

    public interface DbCallback {
        void onSuccess(JSONObject result);
        void onError(String error);
    }

    public interface SelectCallback {
        void onSuccess(JSONArray results);
        void onError(String error);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String error);
    }

    public interface UploadCallback {
        void onSuccess(String publicUrl);
        void onError(String error);
    }


    public interface DeleteCallback extends SimpleCallback {
        void onSuccess();
        void onError(String error);
    }

    public void resetPassword(String email, SimpleCallback callback) {
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email);

                Request request = new Request.Builder()
                        .url(SUPABASE_URL + "/auth/v1/recover")
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Content-Type", "application/json")
                        .post(RequestBody.create(body.toString(), JSON))
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onError(e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        String body = response.body().string();
                        if (response.isSuccessful()) callback.onSuccess();
                        else callback.onError("Failed to send reset email");
                        response.close();
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }
}