package com.shadowvault.ui.onboarding;

import android.content.SharedPreferences;
import android.os.Bundle;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.ui.BaseActivity;

public class OnboardingActivity extends BaseActivity {

    private ViewPager2 mViewPager;
    private MaterialButton mBtnSkip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        mViewPager = findViewById(R.id.view_pager);
        TabLayout dots = findViewById(R.id.tab_dots);
        mBtnSkip = findViewById(R.id.btn_skip);

        mViewPager.setAdapter(new OnboardingAdapter(this));
        new TabLayoutMediator(dots, mViewPager, (tab, pos) -> {}).attach();

        mViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                mBtnSkip.setText(position == 2
                        ? R.string.onboarding_done : R.string.onboarding_skip);
            }
        });

        mBtnSkip.setOnClickListener(v -> finishOnboarding());
    }

    void finishOnboarding() {
        markOnboardingDone();
        finish();
    }

    private void markOnboardingDone() {
        try {
            MasterKey masterKey = new MasterKey.Builder(this)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    this, Constants.PREF_DB, masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
            prefs.edit().putBoolean(Constants.PREF_ONBOARDING_DONE, true).apply();
        } catch (Exception ignored) {}
    }
}