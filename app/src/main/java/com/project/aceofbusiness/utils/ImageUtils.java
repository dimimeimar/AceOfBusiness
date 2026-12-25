package com.project.aceofbusiness.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ImageUtils {
    public static final int FULL_SIZE = 1920;
    public static final int PROFILE_SIZE = 1024;
    public static final int THUMBNAIL_SIZE = 600;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface ImageCallback {
        void onReady(Bitmap image, Bitmap thumbnail);
        void onError();
    }

    private ImageUtils() {
    }

    public static void prepare(Context context, Uri uri, int maxSize, ImageCallback callback) {
        Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                Bitmap image = decode(appContext, uri, maxSize);
                Bitmap thumbnail = scale(image, THUMBNAIL_SIZE);
                MAIN.post(() -> callback.onReady(image, thumbnail));
            } catch (Exception | OutOfMemoryError e) {
                MAIN.post(callback::onError);
            }
        });
    }

    public static String newFileName(String prefix) {
        return prefix + "_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    public static String newFileName(String prefix, Bitmap image) {
        return newFileName(prefix) + "_" + image.getWidth() + "x" + image.getHeight();
    }

    public static String fileNameFromUrl(String url) {
        if (url == null || !url.startsWith("http")) return null;
        String name = url.substring(url.lastIndexOf('/') + 1);
        return name.isEmpty() ? null : name;
    }

    private static Bitmap decode(Context context, Uri uri, int maxSize) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = open(context, uri)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) throw new IOException("Invalid image");

        int sample = 1;
        while (Math.max(options.outWidth, options.outHeight) / (sample * 2) >= maxSize) sample *= 2;
        options.inJustDecodeBounds = false;
        options.inSampleSize = sample;

        Bitmap decoded;
        try (InputStream input = open(context, uri)) {
            decoded = BitmapFactory.decodeStream(input, null, options);
        }
        if (decoded == null) throw new IOException("Invalid image");

        return rotate(scale(decoded, maxSize), readRotation(context, uri));
    }

    private static InputStream open(Context context, Uri uri) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(uri);
        if (input == null) throw new IOException("Cannot open image");
        return input;
    }

    private static int readRotation(Context context, Uri uri) {
        try (InputStream input = open(context, uri)) {
            int orientation = new ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (Exception e) {
            return 0;
        }
    }

    private static Bitmap rotate(Bitmap bitmap, int degrees) {
        if (degrees == 0) return bitmap;
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    private static Bitmap scale(Bitmap bitmap, int maxSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= maxSize && height <= maxSize) return bitmap;
        float ratio = Math.min((float) maxSize / width, (float) maxSize / height);
        return Bitmap.createScaledBitmap(bitmap,
                Math.max(1, Math.round(width * ratio)), Math.max(1, Math.round(height * ratio)), true);
    }
}
