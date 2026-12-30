package com.shadowvault.receivers;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;
import com.shadowvault.Constants;
import com.shadowvault.data.local.AppDatabase;
import com.shadowvault.models.Contact;
import com.shadowvault.models.Message;
import com.shadowvault.security.CipherHelper;
import com.shadowvault.security.KeystoreManager;
import com.shadowvault.utils.PhoneNumberUtils;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.crypto.SecretKey;

/**
 * ContentObserver on content://sms/sent.
 * Captures outgoing messages to protected contacts that were sent by any SMS client,
 * and reconciles messages sent by ShadowVault itself (patching their systemSmsId).
 */
public class SentSmsObserver extends android.database.ContentObserver {

    private static final Uri SENT_URI = Uri.parse("content://sms/sent");
    private static final String[] PROJECTION = {"_id", "address", "body", "date"};
    /** How far back to look for a ShadowVault-sent message awaiting smsId reconciliation. */
    private static final long RECONCILE_WINDOW_MS = 30_000L;

    private final Context mContext;
    private final AppDatabase mDb;
    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();

    public SentSmsObserver(@NonNull Handler handler, @NonNull Context context) {
        super(handler);
        mContext = context.getApplicationContext();
        mDb = AppDatabase.getInstance(mContext);
    }

    public void register() {
        mContext.getContentResolver().registerContentObserver(SENT_URI, true, this);
    }

    public void unregister() {
        mContext.getContentResolver().unregisterContentObserver(this);
    }

    @Override
    public void onChange(boolean selfChange, android.net.Uri uri) {
        mExecutor.execute(() -> processMostRecentSent(mContext, mDb));
    }

    // ── Shared logic (also called by SmsReceiver for Approach B) ─────────────

    @WorkerThread
    static void processMostRecentSent(@NonNull Context context, @NonNull AppDatabase db) {
        try (Cursor cursor = context.getContentResolver().query(
                SENT_URI, PROJECTION, null, null, "date DESC LIMIT 1")) {
            if (cursor == null || !cursor.moveToFirst()) return;

            long smsId   = cursor.getLong(cursor.getColumnIndexOrThrow("_id"));
            String addr  = cursor.getString(cursor.getColumnIndexOrThrow("address"));
            String body  = cursor.getString(cursor.getColumnIndexOrThrow("body"));
            long date    = cursor.getLong(cursor.getColumnIndexOrThrow("date"));

            if (addr == null) return;
            String normalized = PhoneNumberUtils.normalize(addr, "TZ");

            Contact contact = db.contactDao().findByPhoneNumber(normalized);
            if (contact == null) return;

            // Already stored with a real systemSmsId — duplicate guard
            if (db.messageDao().findBySystemSmsId(smsId) != null) return;

            // Was this message sent by ShadowVault? Reconcile its systemSmsId.
            Message pending = db.messageDao()
                    .findPendingOutgoing(contact.id, date - RECONCILE_WINDOW_MS);
            if (pending != null) {
                db.messageDao().updateSystemSmsId(pending.id, smsId);
                return;
            }

            // Sent by another SMS client to a protected contact — import it.
            SecretKey key;
            try {
                key = KeystoreManager.getOrCreateKey(Constants.DB_KEY_ALIAS);
            } catch (Exception e) {
                return;
            }
            String encryptedBody;
            try {
                encryptedBody = CipherHelper.encrypt(body != null ? body : "", key);
            } catch (Exception e) {
                return;
            }

            Message msg = new Message();
            msg.contactId   = contact.id;
            msg.senderNumber = normalized;
            msg.body        = encryptedBody;
            msg.timestamp   = date;
            msg.isRead      = 1;
            msg.direction   = Constants.DIRECTION_OUTGOING;
            msg.systemSmsId = smsId;
            db.messageDao().insert(msg);
        }
    }
}