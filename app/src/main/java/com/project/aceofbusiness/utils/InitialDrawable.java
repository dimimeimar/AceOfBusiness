package com.project.aceofbusiness.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import com.project.aceofbusiness.R;

public class InitialDrawable extends Drawable {
    private final Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String initial;

    public InitialDrawable(Context context, String name) {
        initial = UiUtils.initial(name);
        background.setColor(context.getColor(R.color.accent_dim));
        text.setColor(context.getColor(R.color.accent));
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(context.getResources().getFont(R.font.slab_semibold));
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        canvas.drawRect(bounds, background);
        text.setTextSize(Math.min(bounds.width(), bounds.height()) * 0.42f);
        float baseline = bounds.exactCenterY() - (text.ascent() + text.descent()) / 2f;
        canvas.drawText(initial, bounds.exactCenterX(), baseline, text);
    }

    @Override
    public void setAlpha(int alpha) {
        background.setAlpha(alpha);
        text.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        background.setColorFilter(colorFilter);
        text.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
