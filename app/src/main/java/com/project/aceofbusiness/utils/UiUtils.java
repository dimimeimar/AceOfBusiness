package com.project.aceofbusiness.utils;

import android.content.Context;
import android.util.Patterns;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.project.aceofbusiness.R;

import java.util.Locale;

public final class UiUtils {

    public static final int FADE_MS = 150;

    private UiUtils() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static int categoryColumns(Context context) {
        android.content.res.Configuration config = context.getResources().getConfiguration();
        int columns = (int) (config.screenWidthDp / (112 * Math.max(1f, config.fontScale)));
        return Math.max(2, Math.min(columns, 6));
    }

    public static String initial(String name) {
        String text = name == null ? "" : name.trim();
        return text.isEmpty() ? "?" : text.substring(0, text.offsetByCodePoints(0, 1)).toUpperCase(Locale.getDefault());
    }

    public static void bindRow(View row, int icon, String title, View.OnClickListener listener) {
        ((ImageView) row.findViewById(R.id.rowIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.rowTitle)).setText(title);
        row.setOnClickListener(listener);
    }

    public static void setRowValue(View row, String value) {
        TextView view = row.findViewById(R.id.rowValue);
        view.setText(value);
        view.setVisibility(View.VISIBLE);
    }

    public static void setRowBadge(View row, int count) {
        TextView view = row.findViewById(R.id.rowBadge);
        view.setText(String.valueOf(count));
        view.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    public static int statusColor(Context context, String status) {
        int color;
        switch (status) {
            case "accepted": color = R.color.success; break;
            case "rejected": color = R.color.danger; break;
            case "suggested": color = R.color.info; break;
            case "cancelled": color = R.color.text_secondary; break;
            default: color = R.color.accent;
        }
        return context.getColor(color);
    }

    public static boolean isValidEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static void loadLogo(ImageView imageView, String url, String name) {
        InitialDrawable initial = new InitialDrawable(imageView.getContext(), name);
        if (url == null || !url.startsWith("http")) {
            Glide.with(imageView).clear(imageView);
            imageView.setImageDrawable(initial);
            return;
        }
        Glide.with(imageView)
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.image_loading)
                .error(initial)
                .transition(DrawableTransitionOptions.withCrossFade(FADE_MS))
                .into(imageView);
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
