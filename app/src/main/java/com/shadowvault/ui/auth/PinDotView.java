package com.shadowvault.ui.auth;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.annotation.Nullable;
import com.shadowvault.Constants;
import com.shadowvault.R;

public class PinDotView extends LinearLayout {
    private final ImageView[] mDots = new ImageView[Constants.PIN_LENGTH];
    private int mFilledCount = 0;

    public PinDotView(Context context) { this(context, null); }

    public PinDotView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);

        int dotPx = dp(20);
        int marginPx = dp(12);
        for (int i = 0; i < Constants.PIN_LENGTH; i++) {
            ImageView dot = new ImageView(context);
            dot.setImageResource(R.drawable.ic_pin_dot_empty);
            LayoutParams lp = new LayoutParams(dotPx, dotPx);
            lp.setMargins(marginPx, 0, marginPx, 0);
            dot.setLayoutParams(lp);
            mDots[i] = dot;
            addView(dot);
        }
        updateContentDescription();
    }

    public void push() {
        if (mFilledCount >= Constants.PIN_LENGTH) return;
        ImageView dot = mDots[mFilledCount];
        dot.animate().cancel();
        dot.setImageResource(R.drawable.ic_pin_dot_filled);
        dot.setScaleX(0f);
        dot.setScaleY(0f);
        dot.animate()
                .scaleX(1f).scaleY(1f)
                .setDuration(120)
                .setInterpolator(new OvershootInterpolator(2.5f))
                .start();
        mFilledCount++;
        updateContentDescription();
    }

    public void pop() {
        if (mFilledCount <= 0) return;
        mFilledCount--;
        final ImageView dot = mDots[mFilledCount];
        dot.animate().cancel();
        dot.animate()
                .scaleX(0f).scaleY(0f)
                .setDuration(80)
                .withEndAction(() -> {
                    dot.setImageResource(R.drawable.ic_pin_dot_empty);
                    dot.setScaleX(1f);
                    dot.setScaleY(1f);
                })
                .start();
        updateContentDescription();
    }

    public void clear() {
        for (int i = 0; i < mFilledCount; i++) {
            final ImageView dot = mDots[i];
            dot.animate().cancel();
            dot.animate()
                    .scaleX(0f).scaleY(0f)
                    .setDuration(80)
                    .withEndAction(() -> {
                        dot.setImageResource(R.drawable.ic_pin_dot_empty);
                        dot.setScaleX(1f);
                        dot.setScaleY(1f);
                    })
                    .start();
        }
        mFilledCount = 0;
        updateContentDescription();
    }

    public boolean isFull() { return mFilledCount == Constants.PIN_LENGTH; }

    public int getFilledCount() { return mFilledCount; }

    public void shake() {
        ObjectAnimator.ofFloat(this, "translationX",
                0f, -16f, 16f, -12f, 12f, -8f, 8f, 0f)
                .setDuration(400)
                .start();
    }

    private void updateContentDescription() {
        setContentDescription(getContext().getString(
                R.string.pin_dots_description, mFilledCount, Constants.PIN_LENGTH));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}