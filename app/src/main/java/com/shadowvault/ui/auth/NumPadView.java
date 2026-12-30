package com.shadowvault.ui.auth;

import android.content.Context;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.widget.GridLayout;
import androidx.annotation.Nullable;
import com.google.android.material.button.MaterialButton;
import com.shadowvault.R;

public class NumPadView extends GridLayout {
    public interface OnKeyListener {
        void onDigit(int digit);
        void onBackspace();
    }

    private OnKeyListener mKeyListener;

    // Layout: 1-9 then empty, 0, backspace
    private static final int[] KEY_VALUES = {1, 2, 3, 4, 5, 6, 7, 8, 9, -1, 0, -2};

    public NumPadView(Context context) { this(context, null); }

    public NumPadView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setColumnCount(3);
        int margin = dp(6);

        for (int key : KEY_VALUES) {
            MaterialButton btn = new MaterialButton(context, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            LayoutParams lp = new LayoutParams(
                    spec(UNDEFINED, 1, 1f),
                    spec(UNDEFINED, 1f));
            lp.width = 0;
            lp.height = dp(64);
            lp.setMargins(margin, margin, margin, margin);
            btn.setLayoutParams(lp);

            if (key == -1) {
                btn.setVisibility(INVISIBLE);
            } else if (key == -2) {
                btn.setText("⌫");
                btn.setContentDescription(context.getString(R.string.numpad_delete));
                btn.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    if (mKeyListener != null) mKeyListener.onBackspace();
                });
            } else {
                btn.setText(String.valueOf(key));
                btn.setContentDescription(context.getString(R.string.numpad_digit, key));
                final int digit = key;
                btn.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    if (mKeyListener != null) mKeyListener.onDigit(digit);
                });
            }
            addView(btn);
        }
    }

    public void setOnKeyListener(@Nullable OnKeyListener listener) {
        mKeyListener = listener;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).setEnabled(enabled);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}