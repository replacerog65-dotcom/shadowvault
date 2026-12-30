package com.shadowvault.receivers;

import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.crypto.SecretKey;

/**
 * Primary SMS interception path — active only while ShadowVault is the default SMS app.
 * SMS_DELIVER is delivered exclusively to the default app, and the system does NOT
 * auto-persist the message, so the default app decides where it goes:
 *   - protected contact  → encrypt + store in vault, notify, and do NOT write to the
 *                          system SMS provider (the message stays hidden from the stock app)
 *   - everyone else      → write to the system SMS provider so the stock Messages app shows it
 */
public class SmsDeliverReceiver extends BroadcastReceiver {

    private static final ExecutorService sExecutor = Executors.newCachedThreadPool();

    @Override
    public void onReceive(@NonNull Context context, @NonNull Intent intent) {
        if (!Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(intent.getAction())) return;

        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0) return;

        final String rawAddress = parts[0].getOriginatingAddress();
        if (rawAddress == null) return;
        final long timestamp = parts[0].getTimestampMillis();

        StringBuilder bodyBuilder = new StringBuilder();
        for (SmsMessage part : parts) {
            if (part.getMessageBody() != null) bodyBuilder.append(part.getMessageBody());
        }
        final String body = bodyBuilder.toString();
        final String normalized = PhoneNumberUtils.normalize(rawAddress, "TZ");
        final Context appCtx = context.getApplicationContext();

        sExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(appCtx);
            Contact contact = db.contactDao().findByPhoneNumber(normalized);

            if (contact != null) {
                storeProtected(appCtx, db, contact, normalized, body, timestamp);
            } else {
                reinjectToSystem(appCtx, rawAddress, body, timestamp);
            }
        });
    }

    private static void storeProtected(@NonNull Context appCtx, @NonNull AppDatabase db,
                                       @NonNull Contact contact, @NonNull String normalized,
                                       @NonNull String body, long timestamp) {
        try {
            SecretKey key = KeystoreManager.getOrCreateKey(Constants.DB_KEY_ALIAS);
            String encryptedBody = CipherHelper.encrypt(body, key);

            Message message = new Message();
            message.contactId    = contact.id;
            message.senderNumber = normalized;
            message.body         = encryptedBody;
            message.timestamp    = timestamp > 0 ? timestamp : System.currentTimeMillis();
            message.direction    = Constants.DIRECTION_INCOMING;
            db.messageDao().insert(message);

            NotificationUtils.showSilentAlert(appCtx);
        } catch (Exception ignored) {
            // Silent: never expose plaintext
        }
    }

    private static void reinjectToSystem(@NonNull Context appCtx, @NonNull String rawAddress,
                                         @NonNull String body, long timestamp) {
        try {
            long date = timestamp > 0 ? timestamp : System.currentTimeMillis();
            ContentValues values = new ContentValues();
            values.put(Telephony.Sms.ADDRESS, rawAddress);
            values.put(Telephony.Sms.BODY, body);
            values.put(Telephony.Sms.DATE, date);
            values.put(Telephony.Sms.READ, 0);
            values.put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX);
            appCtx.getContentResolver().insert(Telephony.Sms.CONTENT_URI, values);
        } catch (Exception ignored) {
            // If we can't write it back, better to drop silently than crash the SMS pipeline
        }
    }
}