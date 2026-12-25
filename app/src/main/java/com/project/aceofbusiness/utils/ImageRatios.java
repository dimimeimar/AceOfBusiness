package com.project.aceofbusiness.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ImageRatios {
    private static final String PREFS = "image_ratios";
    private static final int PROBE_SIZE = 400;
    private static final Pattern SIZE_IN_NAME = Pattern.compile("_(\\d+)x(\\d+)(?:_thumb)?\\.jpg$");

    private ImageRatios() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static float get(Context context, String url) {
        if (url == null || url.isEmpty()) return 0f;
        Matcher matcher = SIZE_IN_NAME.matcher(url);
        if (matcher.find()) {
            float width = Float.parseFloat(matcher.group(1));
            float height = Float.parseFloat(matcher.group(2));
            if (width > 0 && height > 0) return width / height;
        }
        return prefs(context).getFloat(url, 0f);
    }

    public static void resolve(Context context, List<String> urls, long timeoutMs, Runnable done) {
        Context appContext = context.getApplicationContext();
        List<String> unknown = new ArrayList<>();
        for (String url : urls) {
            if (url != null && url.startsWith("http") && !unknown.contains(url)
                    && get(appContext, url) == 0f) unknown.add(url);
        }
        if (unknown.isEmpty()) {
            done.run();
            return;
        }

        Handler handler = new Handler(Looper.getMainLooper());
        boolean[] finished = {false};
        int[] remaining = {unknown.size()};
        Runnable finish = () -> {
            if (finished[0]) return;
            finished[0] = true;
            handler.removeCallbacksAndMessages(null);
            done.run();
        };
        handler.postDelayed(finish, timeoutMs);

        for (String url : unknown) {
            Glide.with(appContext)
                    .asBitmap()
                    .load(url)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .override(PROBE_SIZE)
                    .into(new CustomTarget<Bitmap>() {
                        @Override
                        public void onResourceReady(@NonNull Bitmap bitmap, @Nullable Transition<? super Bitmap> transition) {
                            if (bitmap.getHeight() > 0) {
                                prefs(appContext).edit()
                                        .putFloat(url, (float) bitmap.getWidth() / bitmap.getHeight())
                                        .apply();
                            }
                            if (--remaining[0] == 0) finish.run();
                        }

                        @Override
                        public void onLoadFailed(@Nullable Drawable errorDrawable) {
                            if (--remaining[0] == 0) finish.run();
                        }

                        @Override
                        public void onLoadCleared(@Nullable Drawable placeholder) {
                        }
                    });
        }
    }
}
