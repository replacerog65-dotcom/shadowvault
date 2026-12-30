package com.shadowvault.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class AvatarView extends View {

    private static final int[] PALETTE = {
        0xFF1A3C6E, 0xFF2E86C1, 0xFF1ABC9C, 0xFF8E44AD,
        0xFFE74C3C, 0xFF27AE60, 0xFFD35400, 0xFF16A085
    };

    private final Paint mBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String mInitials = "?";

    public AvatarView(@NonNull Context context) {
        this(context, null);
    }

    public AvatarView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mBgPaint.setColor(PALETTE[0]);
        mTextPaint.setColor(Color.WHITE);
        mTextPaint.setTextAlign(Paint.Align.CENTER);
        mTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void setName(@NonNull String name) {
        mInitials = computeInitials(name);
        mBgPaint.setColor(PALETTE[Math.abs(name.hashCode()) % PALETTE.length]);
        setContentDescription(getContext().getString(
                com.shadowvault.R.string.avatar_description, name));
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy);
        canvas.drawCircle(cx, cy, radius, mBgPaint);
        mTextPaint.setTextSize(radius * 0.72f);
        float textY = cy - (mTextPaint.descent() + mTextPaint.ascent()) / 2f;
        canvas.drawText(mInitials, cx, textY, mTextPaint);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        int size = Math.min(getMeasuredWidth(), getMeasuredHeight());
        setMeasuredDimension(size, size);
    }

    @NonNull
    private String computeInitials(@NonNull String name) {
        String t = name.trim();
        if (t.isEmpty()) return "?";
        String[] parts = t.split("\\s+");
        if (parts.length >= 2)
            return (String.valueOf(parts[0].charAt(0)) + parts[1].charAt(0)).toUpperCase();
        return String.valueOf(t.charAt(0)).toUpperCase();
    }
}