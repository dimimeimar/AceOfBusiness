package com.project.aceofbusiness.utils;

import android.content.Context;
import android.util.Patterns;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.project.aceofbusiness.R;

public final class UiUtils {

    public static final int FADE_MS = 150;

    private UiUtils() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static boolean isValidEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static void loadImage(ImageView imageView, String url) {
        if (url == null || !url.startsWith("http")) {
            Glide.with(imageView).clear(imageView);
            imageView.setImageResource(R.drawable.no_image_placeholder);
            return;
        }
        Glide.with(imageView)
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.image_loading)
                .error(R.drawable.no_image_placeholder)
                .transition(DrawableTransitionOptions.withCrossFade(FADE_MS))
                .into(imageView);
    }
}
