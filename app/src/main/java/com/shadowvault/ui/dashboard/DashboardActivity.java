package com.shadowvault.ui.dashboard;

import android.content.Intent;
import android.content.SharedPreferences;
import androidx.core.content.ContextCompat;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.Menu;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.ui.BaseActivity;
import com.shadowvault.ui.auth.LoginActivity;
import com.shadowvault.ui.auth.PinUnlockActivity;
import com.shadowvault.ui.onboarding.OnboardingActivity;
import com.shadowvault.utils.VaultSession;
import com.shadowvault.viewmodel.AuthViewModel;
import com.shadowvault.viewmodel.InboxViewModel;

public class DashboardActivity extends BaseActivity {

    private NavController mNavController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        if (!isOnboardingDone()) {
            startActivity(new Intent(this, OnboardingActivity.class));
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        setProtectedStatus(toolbar);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        NavController navController = navHostFragment.getNavController();
        mNavController = navController;

        AppBarConfiguration appBarConfig = new AppBarConfiguration.Builder(
                R.id.nav_inbox, R.id.nav_call_logs, R.id.nav_contacts).build();
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfig);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavigationUI.setupWithNavController(bottomNav, navController);

        navController.addOnDestinationChangedListener((controller, destination, args) -> {
            if (destination.getId() == R.id.nav_settings) {
                bottomNav.setVisibility(android.view.View.GONE);
            } else {
                bottomNav.setVisibility(android.view.View.VISIBLE);
            }
        });

        // Unread badge on Inbox tab
        InboxViewModel inboxVm = new ViewModelProvider(this).get(InboxViewModel.class);
        BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_inbox);
        badge.setVisible(false);
        inboxVm.totalUnreadCount.observe(this, count -> {
            if (count != null && count > 0) {
                badge.setVisible(true);
                badge.setNumber(count);
            } else {
                badge.setVisible(false);
            }
        });

        AuthViewModel authVm = new ViewModelProvider(this).get(AuthViewModel.class);
        authVm.authState.observe(this, state -> {
            if (state == com.shadowvault.viewmodel.AuthState.UNAUTHENTICATED) {
                startActivity(new Intent(this, LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                finish();
            }
        });

        VaultSession.getInstance().isLocked.observe(this, isLocked -> {
            if (Boolean.TRUE.equals(isLocked)) {
                startActivity(new Intent(this, PinUnlockActivity.class));
            }
        });

    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            mNavController.navigate(R.id.nav_settings);
            return true;
        } else if (id == R.id.action_add_contact) {
            new com.shadowvault.ui.contacts.AddContactBottomSheet()
                    .show(getSupportFragmentManager(), "add_contact");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Boolean.TRUE.equals(VaultSession.getInstance().isLocked.getValue())) {
            startActivity(new Intent(this, PinUnlockActivity.class));
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        NavController nav = navHostFragment.getNavController();
        return nav.navigateUp() || super.onSupportNavigateUp();
    }

    private void setProtectedStatus(@androidx.annotation.NonNull MaterialToolbar toolbar) {
        SpannableString subtitle = new SpannableString("● Protected");
        int green = ContextCompat.getColor(this, R.color.sv_accent_green);
        subtitle.setSpan(new ForegroundColorSpan(green), 0, subtitle.length(), 0);
        toolbar.setSubtitle(subtitle);
    }

    private boolean isOnboardingDone() {
        try {
            MasterKey masterKey = new MasterKey.Builder(this)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    this, Constants.PREF_DB, masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
            return prefs.getBoolean(Constants.PREF_ONBOARDING_DONE, false);
        } catch (Exception e) {
            return false;
        }
    }
}