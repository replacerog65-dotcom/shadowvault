package com.shadowvault.receivers;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;
import com.shadowvault.Constants;
import com.shadowvault.data.local.AppDatabase;
import com.shadowvault.utils.SendEvents;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Receives the PendingIntent fired by SmsManager after each send attempt. */
public class SmsSentReceiver extends BroadcastReceiver {

    private static final ExecutorService sExecutor = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(@NonNull Context context, @NonNull Intent intent) {
        int messageId = intent.getIntExtra(Constants.EXTRA_MESSAGE_ID, -1);
        if (messageId == -1) return;

        if (getResultCode() != Activity.RESULT_OK) {
            sExecutor.execute(() -> {
                AppDatabase.getInstance(context)
                        .messageDao()
                        .updateDirection(messageId, Constants.DIRECTION_OUTGOING_FAILED);
                SendEvents.SEND_FAILURE.postValue(null);
            });
        }
    }
}