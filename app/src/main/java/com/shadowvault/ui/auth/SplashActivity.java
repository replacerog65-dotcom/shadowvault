package com.shadowvault.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import com.google.firebase.auth.FirebaseAuth;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.ui.BaseActivity;

public class SplashActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(this::navigate, Constants.SPLASH_DELAY_MS);
    }

    private void navigate() {
        if (isFinishing()) return;
        Class<?> destination = FirebaseAuth.getInstance().getCurrentUser() != null
                ? PinUnlockActivity.class
                : LoginActivity.class;
        startActivity(new Intent(this, destination));
        finish();
    }
}
