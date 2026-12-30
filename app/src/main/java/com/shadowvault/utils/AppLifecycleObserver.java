package com.shadowvault.utils;

import android.os.SystemClock;
import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;

public class AppLifecycleObserver implements LifecycleEventObserver {
    private long mBackgroundedAt = 0;

    @Override
    public void onStateChanged(@NonNull LifecycleOwner source, @NonNull Lifecycle.Event event) {
        if (event == Lifecycle.Event.ON_STOP) {
            mBackgroundedAt = SystemClock.elapsedRealtime();
        } else if (event == Lifecycle.Event.ON_START) {
            if (mBackgroundedAt == 0) return;
            long elapsed = SystemClock.elapsedRealtime() - mBackgroundedAt;
            if (elapsed > VaultSession.getInstance().getAutoLockTimeoutMs()) {
                VaultSession.getInstance().lock();
            }
            mBackgroundedAt = 0;
        }
    }
}
