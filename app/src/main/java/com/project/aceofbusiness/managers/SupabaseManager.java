package com.project.aceofbusiness.managers;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Dispatcher;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class SupabaseManager {
    public static final String ERROR_NETWORK = "network_error";

    private static SupabaseManager instance;

    private static final String SUPABASE_URL = "https://ycoylrscbbnrmbgrsjtg.supabase.co";
    private static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inljb3lscnNjYmJucm1iZ3JzanRnIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQyMjk3NDQsImV4cCI6MjA3OTgwNTc0NH0.6Bov95gMAmxtq2_jPBM-wQWVOv9Mo1q1DrkpURpADbc";
    private static final String BUCKET_NAME = "business-posts";

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final MediaType JPEG = MediaType.parse("image/jpeg");

    private final OkHttpClient client;
    private final OkHttpClient readClient;
    private final ExecutorService worker = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object refreshLock = new Object();

    private volatile String accessToken = null;
    private volatile String currentUserId = null;
    private volatile String refreshToken = null;
    private volatile SessionListener sessionListener;

    private SupabaseManager() {
        Dispatcher dispatcher = new Dispatcher();
        dispatcher.setMaxRequestsPerHost(12);
        client = new OkHttpClient.Builder()
                .dispatcher(dispatcher)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .pingInterval(15, TimeUnit.SECONDS)
                .build();
        readClient = client.newBuilder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build();
    }

    public static synchronized SupabaseManager getInstance() {
        if (instance == null) {
            instance = new SupabaseManager();
        }
        return instance;
    }

    public void setSessionListener(SessionListener listener) {
        this.sessionListener = listener;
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

    private static class Result {
        final int code;
        final String body;

        Result(int code, String body) {
            this.code = code;
            this.body = body;
        }

        boolean isSuccessful() {
            return code >= 200 && code < 300;
        }

        String errorMessage(String fallback) {
            try {
                JSONObject json = new JSONObject(body);
                for (String key : new String[]{"message", "msg", "error_description", "error"}) {
                    String value = json.optString(key, "");
                    if (!value.isEmpty()) return value;
                }
            } catch (Exception e) {
                return fallback + " (" + code + ")";
            }
            return fallback + " (" + code + ")";
        }
    }

    private interface ResultHandler {
        void onResult(Result result);
        void onFailure(String error);
    }

    private Request.Builder builder(String path) {
        return new Request.Builder()
                .url(SUPABASE_URL + path)
                .header("apikey", SUPABASE_ANON_KEY);
    }

    private Request authorize(Request request, String token) {
        return request.newBuilder()
                .header("Authorization", "Bearer " + (token != null ? token : SUPABASE_ANON_KEY))
                .build();
    }

    private RequestBody jsonBody(JSONObject data) {
        return RequestBody.create(data.toString(), JSON);
    }

    private Result executeOnce(Request request) throws IOException {
        OkHttpClient caller = "GET".equals(request.method()) ? readClient : client;
        try (Response response = caller.newCall(request).execute()) {
            return new Result(response.code(), response.body().string());
        }
    }

    private Result executeAuthorized(Request request) throws IOException {
        String token = accessToken;
        Result result = executeOnce(authorize(request, token));
        if (isTokenExpired(result) && token != null && refreshAccessToken(token)) {
            return executeOnce(authorize(request, accessToken));
        }
        return result;
    }

    private void enqueueAuthorized(Request request, ResultHandler handler) {
        String token = accessToken;
        boolean isRead = "GET".equals(request.method());
        OkHttpClient caller = isRead ? readClient : client;
        caller.newCall(authorize(request, token)).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (!isRead) {
                    deliverFailure(handler, e);
                    return;
                }
                try {
                    Result result = executeAuthorized(request);
                    mainHandler.post(() -> handler.onResult(result));
                } catch (IOException retryError) {
                    deliverFailure(handler, retryError);
                }
            }

            @Override
            public void onResponse(Call call, Response response) {
                Result result;
                try (Response r = response) {
                    result = new Result(r.code(), r.body().string());
                } catch (IOException e) {
                    deliverFailure(handler, e);
                    return;
                }
                if (isTokenExpired(result) && token != null && refreshAccessToken(token)) {
                    try {
                        result = executeOnce(authorize(request, accessToken));
                    } catch (IOException e) {
                        deliverFailure(handler, e);
                        return;
                    }
                }
                Result delivered = result;
                mainHandler.post(() -> handler.onResult(delivered));
            }
        });
    }

    private void enqueuePublic(Request request, ResultHandler handler) {
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                mainHandler.post(() -> handler.onFailure(ERROR_NETWORK));
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response r = response) {
                    Result result = new Result(r.code(), r.body().string());
                    mainHandler.post(() -> handler.onResult(result));
                } catch (IOException e) {
                    mainHandler.post(() -> handler.onFailure(ERROR_NETWORK));
                }
            }
        });
    }

    private void deliverFailure(ResultHandler handler, Exception e) {
        String message = e.getMessage() != null ? e.getMessage() : ERROR_NETWORK;
        mainHandler.post(() -> handler.onFailure(message));
    }

    private boolean isTokenExpired(Result result) {
        if (result.code == 401) return true;
        if (result.code != 400 && result.code != 403) return false;
        return result.body.contains("jwt expired")
                || result.body.contains("JWT expired")
                || result.body.contains("\"exp\" claim timestamp check failed")
                || result.body.contains("\\\"exp\\\" claim timestamp check failed");
    }

    private boolean refreshAccessToken(String failedToken) {
        synchronized (refreshLock) {
            String current = accessToken;
            if (current == null) return false;
            if (!current.equals(failedToken)) return true;

            String usedRefreshToken = refreshToken;
            if (usedRefreshToken == null || usedRefreshToken.isEmpty()) {
                notifySessionExpired(failedToken);
                return false;
            }

            try {
                JSONObject body = new JSONObject();
                body.put("refresh_token", usedRefreshToken);
                Result result = executeOnce(builder("/auth/v1/token?grant_type=refresh_token")
                        .post(jsonBody(body))
                        .build());

                if (!usedRefreshToken.equals(refreshToken)) return false;

                if (result.isSuccessful()) {
                    JSONObject json = new JSONObject(result.body);
                    String newAccess = json.getString("access_token");
                    String newRefresh = json.optString("refresh_token", usedRefreshToken);
                    accessToken = newAccess;
                    refreshToken = newRefresh;
                    SessionListener listener = sessionListener;
                    if (listener != null) listener.onSessionRefreshed(newAccess, newRefresh);
                    return true;
                }

                if (result.code == 400 || result.code == 401 || result.code == 403) {
                    notifySessionExpired(failedToken);
                }
                return false;
            } catch (Exception e) {
                return false;
            }
        }
    }

    private void notifySessionExpired(String failedToken) {
        mainHandler.post(() -> {
            SessionListener listener = sessionListener;
            if (listener != null && failedToken.equals(accessToken)) listener.onSessionExpired();
        });
    }

    public void signUp(String email, String password, String displayName, AuthCallback callback) {
        try {
            JSONObject metadata = new JSONObject();
            metadata.put("display_name", displayName);
            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("password", password);
            body.put("data", metadata);
            authenticate("/auth/v1/signup", body, "Sign up failed", callback);
        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    public void signIn(String email, String password, AuthCallback callback) {
        try {
            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("password", password);
            authenticate("/auth/v1/token?grant_type=password", body, "Sign in failed", callback);
        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    private void authenticate(String path, JSONObject body, String fallbackError, AuthCallback callback) {
        enqueuePublic(builder(path).post(jsonBody(body)).build(), new ResultHandler() {
            @Override
            public void onResult(Result result) {
                if (!result.isSuccessful()) {
                    callback.onError(result.code >= 500 ? ERROR_NETWORK : result.errorMessage(fallbackError));
                    return;
                }
                String userId;
                String token;
                String refresh;
                try {
                    JSONObject json = new JSONObject(result.body);
                    token = json.getString("access_token");
                    refresh = json.optString("refresh_token", "");
                    userId = json.getJSONObject("user").getString("id");
                } catch (Exception e) {
                    callback.onError(fallbackError);
                    return;
                }
                accessToken = token;
                refreshToken = refresh;
                currentUserId = userId;
                callback.onSuccess(userId, token, refresh);
            }

            @Override
            public void onFailure(String error) {
                callback.onError(error);
            }
        });
    }

    public void signOut() {
        if (accessToken == null) return;
        Request request = authorize(builder("/auth/v1/logout?scope=local")
                .post(RequestBody.create("", JSON))
                .build(), accessToken);
        enqueuePublic(request, new ResultHandler() {
            @Override
            public void onResult(Result result) {
            }

            @Override
            public void onFailure(String error) {
            }
        });
    }

    public void resetPassword(String email, SimpleCallback callback) {
        try {
            JSONObject body = new JSONObject();
            body.put("email", email);
            enqueuePublic(builder("/auth/v1/recover").post(jsonBody(body)).build(),
                    simpleHandler("Failed to send reset email", callback));
        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    public void updatePassword(String recoveryToken, String newPassword, SimpleCallback callback) {
        try {
            JSONObject body = new JSONObject();
            body.put("password", newPassword);
            Request request = authorize(builder("/auth/v1/user").put(jsonBody(body)).build(), recoveryToken);
            enqueuePublic(request, simpleHandler("Failed to update password", callback));
        } catch (Exception e) {
            callback.onError(e.getMessage());
        }
    }

    public void invokeFunction(String name, JSONObject data, SimpleCallback callback) {
        enqueueAuthorized(builder("/functions/v1/" + name).post(jsonBody(data)).build(),
                simpleHandler("Request failed", callback));
    }

    public void insert(String table, JSONObject data, DbCallback callback) {
        enqueueAuthorized(builder("/rest/v1/" + table)
                .header("Prefer", "return=representation")
                .post(jsonBody(data))
                .build(), dbHandler(false, callback));
    }

    public void update(String table, String filter, JSONObject data, DbCallback callback) {
        enqueueAuthorized(builder("/rest/v1/" + table + "?" + filter)
                .header("Prefer", "return=representation")
                .patch(jsonBody(data))
                .build(), dbHandler(true, callback));
    }

    public void delete(String table, String filter, SimpleCallback callback) {
        enqueueAuthorized(builder("/rest/v1/" + table + "?" + filter).delete().build(),
                simpleHandler("Delete failed", callback));
    }

    public void deleteReturning(String table, String filter, SelectCallback callback) {
        enqueueAuthorized(builder("/rest/v1/" + table + "?" + filter)
                .header("Prefer", "return=representation")
                .delete()
                .build(), rowsHandler("Delete failed", callback));
    }

    public void select(String table, String query, SelectCallback callback) {
        enqueueAuthorized(builder("/rest/v1/" + table + "?" + query)
                .header("Accept", "application/json")
                .get()
                .build(), rowsHandler("Query failed", callback));
    }

    private ResultHandler rowsHandler(String fallbackError, SelectCallback callback) {
        return new ResultHandler() {
            @Override
            public void onResult(Result result) {
                if (!result.isSuccessful()) {
                    callback.onError(result.errorMessage(fallbackError));
                    return;
                }
                JSONArray rows;
                try {
                    rows = new JSONArray(result.body);
                } catch (Exception e) {
                    callback.onError(fallbackError);
                    return;
                }
                callback.onSuccess(rows);
            }

            @Override
            public void onFailure(String error) {
                callback.onError(error);
            }
        };
    }

    private ResultHandler simpleHandler(String fallbackError, SimpleCallback callback) {
        return new ResultHandler() {
            @Override
            public void onResult(Result result) {
                if (result.isSuccessful()) callback.onSuccess();
                else callback.onError(result.errorMessage(fallbackError));
            }

            @Override
            public void onFailure(String error) {
                callback.onError(error);
            }
        };
    }

    private ResultHandler dbHandler(boolean requireRow, DbCallback callback) {
        return new ResultHandler() {
            @Override
            public void onResult(Result result) {
                if (!result.isSuccessful()) {
                    callback.onError(result.errorMessage("Operation failed"));
                    return;
                }
                JSONObject row = new JSONObject();
                boolean found = false;
                try {
                    if (result.body.startsWith("[")) {
                        JSONArray rows = new JSONArray(result.body);
                        if (rows.length() > 0) {
                            row = rows.getJSONObject(0);
                            found = true;
                        }
                    } else if (result.body.startsWith("{")) {
                        row = new JSONObject(result.body);
                        found = true;
                    }
                } catch (Exception e) {
                    callback.onError("Operation failed");
                    return;
                }
                if (requireRow && !found) callback.onError("No rows updated");
                else callback.onSuccess(row);
            }

            @Override
            public void onFailure(String error) {
                callback.onError(error);
            }
        };
    }

    public void deleteAccount(SimpleCallback callback) {
        worker.execute(() -> {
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
                    executeAuthorized(builder("/storage/v1/object/" + BUCKET_NAME + "/" + file).delete().build());
                }

                Result result = executeAuthorized(builder("/rest/v1/rpc/delete_my_account")
                        .post(RequestBody.create("{}", JSON))
                        .build());

                mainHandler.post(() -> {
                    if (result.isSuccessful()) callback.onSuccess();
                    else callback.onError(result.errorMessage("Delete failed"));
                });
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    private JSONArray fetchArray(String path) throws Exception {
        Result result = executeAuthorized(builder("/rest/v1/" + path).get().build());
        if (!result.isSuccessful()) throw new IOException("Fetch failed: " + result.code);
        return new JSONArray(result.body);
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

    public void uploadImage(Bitmap bitmap, String fileName, UploadCallback callback) {
        worker.execute(() -> {
            try {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, output);

                Request request = builder("/storage/v1/object/" + BUCKET_NAME + "/" + fileName)
                        .header("Content-Type", "image/jpeg")
                        .post(RequestBody.create(output.toByteArray(), JPEG))
                        .build();

                enqueueAuthorized(request, new ResultHandler() {
                    @Override
                    public void onResult(Result result) {
                        if (result.isSuccessful()) {
                            callback.onSuccess(SUPABASE_URL + "/storage/v1/object/public/" + BUCKET_NAME + "/" + fileName);
                        } else {
                            callback.onError(result.errorMessage("Upload failed"));
                        }
                    }

                    @Override
                    public void onFailure(String error) {
                        callback.onError(error);
                    }
                });
            } catch (Exception | OutOfMemoryError e) {
                mainHandler.post(() -> callback.onError(String.valueOf(e.getMessage())));
            }
        });
    }

    public void deleteImage(String fileName, SimpleCallback callback) {
        enqueueAuthorized(builder("/storage/v1/object/" + BUCKET_NAME + "/" + fileName).delete().build(),
                simpleHandler("Delete failed", callback));
    }

    public interface SessionListener {
        void onSessionRefreshed(String accessToken, String refreshToken);
        void onSessionExpired();
    }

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
}
