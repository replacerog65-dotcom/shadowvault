package com.shadowvault.ui.settings;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.ui.auth.LoginActivity;
import com.shadowvault.ui.auth.PinSetupActivity;
import com.shadowvault.utils.SmsAppUtils;
import com.shadowvault.utils.VaultSession;
import com.shadowvault.viewmodel.AuthViewModel;

public class SettingsFragment extends PreferenceFragmentCompat {

    private final ActivityResultLauncher<Intent> mDefaultSmsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {});

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.google.android.material.transition.MaterialSharedAxis enter =
                new com.google.android.material.transition.MaterialSharedAxis(
                        com.google.android.material.transition.MaterialSharedAxis.Z, true);
        enter.setDuration(300);
        setEnterTransition(enter);
        com.google.android.material.transition.MaterialSharedAxis ret =
                new com.google.android.material.transition.MaterialSharedAxis(
                        com.google.android.material.transition.MaterialSharedAxis.Z, false);
        ret.setDuration(300);
        setReturnTransition(ret);
    }

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState,
                                    @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);
        wirePreferences();
    }

    private void wirePreferences() {
        // Auto-lock
        ListPreference autoLock = findPreference(Constants.PREF_AUTO_LOCK_SECONDS);
        if (autoLock != null) {
            autoLock.setOnPreferenceChangeListener((pref, newValue) -> {
                int seconds = Integer.parseInt((String) newValue);
                long ms = seconds <= 0 ? Long.MAX_VALUE : seconds * 1000L;
                VaultSession.getInstance().setAutoLockTimeoutMs(ms);
                return true;
            });
        }

        // Theme
        ListPreference theme = findPreference(Constants.PREF_THEME);
        if (theme != null) {
            theme.setOnPreferenceChangeListener((pref, newValue) -> {
                applyTheme((String) newValue);
                return true;
            });
        }

        // Change PIN
        Preference changePin = findPreference(Constants.PREF_CHANGE_PIN);
        if (changePin != null) {
            changePin.setOnPreferenceClickListener(pref -> {
                startActivity(new Intent(requireContext(), PinSetupActivity.class));
                return true;
            });
        }

        // Default SMS app
        Preference defaultSms = findPreference("default_sms_app");
        if (defaultSms != null) {
            defaultSms.setOnPreferenceClickListener(pref -> {
                Intent intent = SmsAppUtils.buildDefaultSmsRequestIntent(requireContext());
                if (intent != null) {
                    mDefaultSmsLauncher.launch(intent);
                } else {
                    Toast.makeText(requireContext(),
                            R.string.default_sms_already, Toast.LENGTH_SHORT).show();
                }
                return true;
            });
        }

        // Logout
        Preference logout = findPreference("logout");
        if (logout != null) {
            logout.setOnPreferenceClickListener(pref -> {
                AuthViewModel authVm = new ViewModelProvider(requireActivity())
                        .get(AuthViewModel.class);
                authVm.logout();
                startActivity(new Intent(requireContext(), LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                return true;
            });
        }

        // App version
        Preference version = findPreference("app_version");
        if (version != null) {
            version.setSummary(getVersionName());
        }
    }

    @NonNull
    private String getVersionName() {
        try {
            PackageInfo info = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0);
            return info.versionName != null ? info.versionName : "—";
        } catch (PackageManager.NameNotFoundException e) {
            return "—";
        }
    }

    private void applyTheme(@NonNull String value) {
        switch (value) {
            case "light":
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case "dark":
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
}