package com.project.aceofbusiness.ui.views;

import android.content.Context;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatImageView;

public class RatioImageView extends AppCompatImageView {
    private static final float MIN_RATIO = 0.5f;
    private static final float MAX_RATIO = 2f;

    private float ratio = 1f;

    public RatioImageView(Context context) {
        super(context);
    }

    public RatioImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public RatioImageView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setRatio(float value) {
        float next = value > 0f ? Math.max(MIN_RATIO, Math.min(MAX_RATIO, value)) : 1f;
        if (next == ratio) return;
        ratio = next;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(width, Math.round(width / ratio));
    }
}
