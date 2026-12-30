package com.shadowvault.utils;

import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Telephony;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Helpers for checking / requesting the default-SMS-app role. */
public final class SmsAppUtils {

    private SmsAppUtils() {}

    /** True when ShadowVault is the device's default SMS application. */
    public static boolean isDefaultSmsApp(@NonNull Context context) {
        String defaultPkg = Telephony.Sms.getDefaultSmsPackage(context);
        return context.getPackageName().equals(defaultPkg);
    }

    /**
     * Builds the intent that asks the user to make ShadowVault the default SMS app.
     * Uses RoleManager on API 29+, falling back to the legacy change-default intent.
     * Returns null if the role isn't available or is already held.
     */
    @Nullable
    public static Intent buildDefaultSmsRequestIntent(@NonNull Context context) {
        if (isDefaultSmsApp(context)) return null;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager rm = (RoleManager) context.getSystemService(Context.ROLE_SERVICE);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_SMS) && !rm.isRoleHeld(RoleManager.ROLE_SMS)) {
                return rm.createRequestRoleIntent(RoleManager.ROLE_SMS);
            }
            return null;
        }

        Intent intent = new Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);
        intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.getPackageName());
        return intent;
    }
}