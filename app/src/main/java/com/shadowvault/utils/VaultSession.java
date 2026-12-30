package com.shadowvault.utils;

import androidx.lifecycle.MutableLiveData;
import com.shadowvault.Constants;

public final class VaultSession {
    private static final VaultSession sInstance = new VaultSession();

    public final MutableLiveData<Boolean> isLocked = new MutableLiveData<>(false);
    private long mAutoLockTimeoutMs = Constants.DEFAULT_AUTO_LOCK_MS;

    private VaultSession() {}

    public static VaultSession getInstance() {
        return sInstance;
    }

    public void lock() {
        isLocked.postValue(true);
    }

    public void unlock() {
        isLocked.setValue(false);
    }

    public long getAutoLockTimeoutMs() {
        return mAutoLockTimeoutMs;
    }

    public void setAutoLockTimeoutMs(long ms) {
        mAutoLockTimeoutMs = ms;
    }
}
