package com.shadowvault.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;

/**
 * Required for default-SMS-app eligibility (Android mandates a WAP_PUSH_DELIVER receiver).
 * Full MMS interception is out of scope; this is a no-op handler so the app can still hold
 * the default-SMS role for plain-text SMS interception.
 */
public class MmsDeliverReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(@NonNull Context context, @NonNull Intent intent) {
        // No-op: MMS handling not implemented.
    }
}