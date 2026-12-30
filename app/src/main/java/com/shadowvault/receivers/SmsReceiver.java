package com.shadowvault.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import androidx.annotation.NonNull;
import com.shadowvault.Constants;
import com.shadowvault.data.local.AppDatabase;
import com.shadowvault.models.Contact;
import com.shadowvault.models.Message;
import com.shadowvault.security.CipherHelper;
import com.shadowvault.security.KeystoreManager;
import com.shadowvault.utils.NotificationUtils;
import com.shadowvault.utils.PhoneNumberUtils;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.SecretKey;

public class SmsReceiver extends BroadcastReceiver {
    private static final ExecutorService sExecutor = Executors.newCachedThreadPool();

    @Override
    public void onReceive(@NonNull Context context, @NonNull Intent intent) {
        String action = intent.getAction();

        if (Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(action)) {
            handleIncoming(context, intent);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && "android.provider.Telephony.SMS_SENT".equals(action)) {
            AppDatabase db = AppDatabase.getInstance(context);
            sExecutor.execute(() -> SentSmsObserver.processMostRecentSent(context, db));
        }
    }

    private void handleIncoming(@NonNull Context context, @NonNull Intent intent) {
        // When ShadowVault is the default SMS app, SmsDeliverReceiver (SMS_DELIVER) is the
        // authoritative path. Ignore the informational SMS_RECEIVED here to avoid duplicates.
        if (com.shadowvault.utils.SmsAppUtils.isDefaultSmsApp(context)) return;

        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages == null || messages.length == 0) return;

        String rawAddress = messages[0].getOriginatingAddress();
        if (rawAddress == null) return;

        String normalizedNumber = PhoneNumberUtils.normalize(rawAddress, "TZ");

        StringBuilder bodyBuilder = new StringBuilder();
        for (SmsMessage msg : messages) {
            if (msg.getMessageBody() != null) bodyBuilder.append(msg.getMessageBody());
        }
        String body = bodyBuilder.toString();

        AppDatabase db = AppDatabase.getInstance(context);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean matched = new AtomicBoolean(false);
        AtomicReference<Contact> foundContact = new AtomicReference<>();

        sExecutor.execute(() -> {
            try {
                Contact contact = db.contactDao().findByPhoneNumber(normalizedNumber);
                if (contact != null) {
                    matched.set(true);
                    foundContact.set(contact);
                }
            } finally {
                latch.countDown();
            }
        });

        boolean completed;
        try {
            completed = latch.await(Constants.SMS_LOOKUP_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            completed = false;
        }

        if (!completed || !matched.get()) return;

        // abortBroadcast must be called in onReceive — we are still on the main thread
        abortBroadcast();

        Contact contact = foundContact.get();
        sExecutor.execute(() -> {
            try {
                SecretKey key = KeystoreManager.getOrCreateKey(Constants.DB_KEY_ALIAS);
                String encryptedBody = CipherHelper.encrypt(body, key);

                Message message = new Message();
                message.contactId = contact.id;
                message.senderNumber = normalizedNumber;
                message.body = encryptedBody;
                message.timestamp = System.currentTimeMillis();
                message.direction = Constants.DIRECTION_INCOMING;
                db.messageDao().insert(message);

                NotificationUtils.showSilentAlert(context);
            } catch (Exception ignored) {
                // Silent: better to lose the notification than expose plaintext
            }
        });
    }
}