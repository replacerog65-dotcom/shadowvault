package com.shadowvault.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.ui.auth.PinUnlockActivity;
import com.shadowvault.ui.dashboard.DashboardActivity;

public final class NotificationUtils {

    private NotificationUtils() {}

    public static void showSilentAlert(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context,
                        android.Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        NotificationChannel channel = new NotificationChannel(
                Constants.CHANNEL_ID_VAULT_ALERTS,
                "Vault Alerts",
                NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null, null);
        channel.enableVibration(false);
        nm.createNotificationChannel(channel);

        Boolean isLocked = VaultSession.getInstance().isLocked.getValue();
        Class<?> target = Boolean.TRUE.equals(isLocked)
                ? PinUnlockActivity.class
                : DashboardActivity.class;

        Intent intent = new Intent(context, target)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        nm.notify(Constants.NOTIFICATION_ID_NEW_MESSAGE,
                new NotificationCompat.Builder(context, Constants.CHANNEL_ID_VAULT_ALERTS)
                        .setContentTitle(context.getString(R.string.notification_new_message_title))
                        .setContentText(context.getString(R.string.notification_new_message_text))
                        .setSmallIcon(R.drawable.ic_shield)
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setAutoCancel(true)
                        .setContentIntent(pi)
                        .setSilent(true)
                        .build());
    }
}