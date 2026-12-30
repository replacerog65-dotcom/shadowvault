package com.shadowvault.services;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import androidx.annotation.Nullable;

/**
 * Required for default-SMS-app eligibility (handles ACTION_RESPOND_VIA_MESSAGE — the
 * "quick reply" path invoked from the dialer). No quick-reply UI is implemented, so this
 * is a minimal service that simply exists to satisfy the role requirement.
 */
public class HeadlessSmsSendService extends Service {
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}