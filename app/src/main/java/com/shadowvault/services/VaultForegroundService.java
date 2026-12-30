package com.shadowvault.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.receivers.SentSmsObserver;

public class VaultForegroundService extends Service {

    private SentSmsObserver mSentSmsObserver;

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(this,
                    Constants.NOTIFICATION_ID_FOREGROUND_SERVICE,
                    buildNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(Constants.NOTIFICATION_ID_FOREGROUND_SERVICE, buildNotification());
        }
        mSentSmsObserver = new SentSmsObserver(new Handler(Looper.getMainLooper()), this);
        mSentSmsObserver.register();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mSentSmsObserver != null) {
            mSentSmsObserver.unregister();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createChannel() {
        NotificationChannel channel = new NotificationChannel(
                Constants.CHANNEL_ID_VAULT_MONITOR,
                "Vault Monitor",
                NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null, null);
        channel.enableVibration(false);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, Constants.CHANNEL_ID_VAULT_MONITOR)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.notification_vault_monitor_text))
                .setSmallIcon(R.drawable.ic_shield)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setSilent(true)
                .build();
    }
}