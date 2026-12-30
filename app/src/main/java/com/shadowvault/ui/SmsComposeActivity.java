package com.shadowvault.ui;

import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.shadowvault.ui.dashboard.DashboardActivity;

/**
 * Required for default-SMS-app eligibility (handles sms:/smsto:/mms:/mmsto: SENDTO intents
 * so the OS sees a compose entry point). ShadowVault doesn't expose a generic composer, so
 * this routes the user into the vault dashboard.
 */
public class SmsComposeActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startActivity(new Intent(this, DashboardActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
    }
}