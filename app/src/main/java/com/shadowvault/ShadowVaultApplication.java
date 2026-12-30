package com.shadowvault;

import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.lifecycle.ProcessLifecycleOwner;
import androidx.preference.PreferenceManager;
import com.google.firebase.FirebaseApp;
import com.shadowvault.services.VaultForegroundService;
import com.shadowvault.utils.AppLifecycleObserver;
import com.shadowvault.utils.VaultSession;

public class ShadowVaultApplication extends Application {

    static {
        System.loadLibrary("sqlcipher");
    }

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(new AppLifecycleObserver());
        loadAutoLockPreference();
        startForegroundService(new Intent(this, VaultForegroundService.class));
    }

    private void loadAutoLockPreference() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        String value = prefs.getString(Constants.PREF_AUTO_LOCK_SECONDS,
                String.valueOf(Constants.DEFAULT_AUTO_LOCK_SECONDS));
        int seconds;
        try {
            seconds = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            seconds = Constants.DEFAULT_AUTO_LOCK_SECONDS;
        }
        long ms = seconds <= 0 ? Long.MAX_VALUE : seconds * 1000L;
        VaultSession.getInstance().setAutoLockTimeoutMs(ms);
    }
}