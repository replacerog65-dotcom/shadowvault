package com.shadowvault.repository;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.telephony.SmsManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.shadowvault.Constants;
import com.shadowvault.data.local.AppDatabase;
import com.shadowvault.data.local.MessageDao;
import com.shadowvault.models.Contact;
import com.shadowvault.models.ConversationSummary;
import com.shadowvault.models.Message;
import com.shadowvault.receivers.SmsSentReceiver;
import com.shadowvault.security.CipherHelper;
import com.shadowvault.security.KeystoreManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import javax.crypto.SecretKey;

public class MessageRepository {
    private final MessageDao mMessageDao;
    private final Executor mExecutor;
    @Nullable private final SecretKey mTestKey;
    @Nullable private final Context mAppContext;

    public MessageRepository(@NonNull Context context) {
        mMessageDao  = AppDatabase.getInstance(context).messageDao();
        mExecutor    = Executors.newSingleThreadExecutor();
        mTestKey     = null;
        mAppContext  = context.getApplicationContext();
    }

    MessageRepository(@NonNull MessageDao messageDao, @Nullable SecretKey testKey,
                      @NonNull Executor executor) {
        mMessageDao = messageDao;
        mTestKey    = testKey;
        mExecutor   = executor;
        mAppContext = null;
    }

    // ── Read operations ───────────────────────────────────────────────────────

    @NonNull
    public LiveData<List<ConversationSummary>> getConversations() {
        return Transformations.map(mMessageDao.getConversationSummaries(), summaries -> {
            if (summaries == null) return null;
            SecretKey key = loadKey();
            List<ConversationSummary> result = new ArrayList<>(summaries.size());
            for (ConversationSummary s : summaries) {
                ConversationSummary copy = new ConversationSummary();
                copy.contactId       = s.contactId;
                copy.displayName     = s.displayName;
                copy.phoneNumber     = s.phoneNumber;
                copy.lastTimestamp   = s.lastTimestamp;
                copy.unreadCount     = s.unreadCount;
                copy.lastDirection   = s.lastDirection != null ? s.lastDirection : "";
                copy.lastMessageBody = (s.lastMessageBody == null || s.lastMessageBody.isEmpty())
                        ? "" : decrypt(s.lastMessageBody, key);
                result.add(copy);
            }
            return result;
        });
    }

    /**
     * Full conversation for a contact — vault messages (decrypted) merged live with the
     * system SMS provider for that number, deduplicated by systemSmsId, sorted oldest-first.
     * Mirrors {@code CallLogRepository.getCallsForContact} so the inbox shows the complete
     * history regardless of when the contact was added.
     */
    @NonNull
    public LiveData<List<Message>> getMessagesForContact(@NonNull Contact contact) {
        LiveData<List<Message>> roomSource = mMessageDao.getByContactId(contact.id);
        return Transformations.switchMap(roomSource, encrypted -> {
            MutableLiveData<List<Message>> result = new MutableLiveData<>();
            mExecutor.execute(() -> {
                SecretKey key = loadKey();
                List<Message> merged = new ArrayList<>();
                Set<Long> roomSmsIds = new HashSet<>();
                if (encrypted != null) {
                    for (Message m : encrypted) {
                        merged.add(decryptCopy(m, key));
                        if (m.systemSmsId != -1) roomSmsIds.add(m.systemSmsId);
                    }
                }
                if (mAppContext != null) {
                    addSystemSms(merged, roomSmsIds, contact, Uri.parse("content://sms/inbox"),
                            Constants.DIRECTION_INCOMING);
                    addSystemSms(merged, roomSmsIds, contact, Uri.parse("content://sms/sent"),
                            Constants.DIRECTION_OUTGOING);
                }
                Collections.sort(merged, (a, b) -> Long.compare(a.timestamp, b.timestamp));
                result.postValue(merged);
            });
            return result;
        });
    }

    @NonNull
    private Message decryptCopy(@NonNull Message m, SecretKey key) {
        Message copy = new Message();
        copy.id           = m.id;
        copy.contactId    = m.contactId;
        copy.senderNumber = m.senderNumber;
        copy.timestamp    = m.timestamp;
        copy.isRead       = m.isRead;
        copy.direction    = m.direction;
        copy.systemSmsId  = m.systemSmsId;
        copy.body         = decrypt(m.body, key);
        return copy;
    }

    private void addSystemSms(@NonNull List<Message> out, @NonNull Set<Long> roomSmsIds,
                              @NonNull Contact contact, @NonNull Uri uri, @NonNull String direction) {
        String e164  = contact.phoneNumber;
        String local = e164.startsWith("+255") ? "0" + e164.substring(4) : e164;
        String selection = "address=? OR address=?";
        String[] args = {e164, local};
        String[] projection = {"_id", "body", "date"};

        try (Cursor cursor = mAppContext.getContentResolver()
                .query(uri, projection, selection, args, "date ASC")) {
            if (cursor == null) return;
            int idxId   = cursor.getColumnIndexOrThrow("_id");
            int idxBody = cursor.getColumnIndexOrThrow("body");
            int idxDate = cursor.getColumnIndexOrThrow("date");
            while (cursor.moveToNext()) {
                long smsId = cursor.getLong(idxId);
                if (roomSmsIds.contains(smsId)) continue; // already in the vault (imported)
                Message m = new Message();
                m.contactId    = contact.id;
                m.senderNumber = contact.phoneNumber;
                m.body         = cursor.getString(idxBody) != null ? cursor.getString(idxBody) : "";
                m.timestamp    = cursor.getLong(idxDate);
                m.isRead       = 1;
                m.direction    = direction;
                m.systemSmsId  = smsId;
                out.add(m);
            }
        } catch (Exception ignored) {
            // No READ_SMS or provider error — fall back to vault-only history
        }
    }

    @NonNull
    public LiveData<Integer> getTotalUnreadCount() {
        return mMessageDao.getTotalUnreadCount();
    }

    // ── Write operations ──────────────────────────────────────────────────────

    public void markAsRead(int contactId) {
        mExecutor.execute(() -> mMessageDao.markAsRead(contactId));
    }

    public void deleteMessage(int messageId) {
        mExecutor.execute(() -> mMessageDao.deleteById(messageId));
    }

    public void deleteConversation(int contactId) {
        mExecutor.execute(() -> mMessageDao.deleteByContactId(contactId));
    }

    /**
     * Encrypts {@code plainBody}, inserts an OUTGOING message, calls {@code onInserted}
     * (from the background thread), then dispatches the SMS via SmsManager with a
     * PendingIntent so SmsSentReceiver can update the direction to OUTGOING_FAILED on error.
     */
    public void sendMessage(@NonNull Contact contact, @NonNull String plainBody,
                            @Nullable Runnable onInserted) {
        mExecutor.execute(() -> {
            SecretKey key = loadKey();
            if (key == null) return;
            String ciphertext;
            try {
                ciphertext = CipherHelper.encrypt(plainBody, key);
            } catch (Exception e) {
                return;
            }
            Message msg = new Message();
            msg.contactId    = contact.id;
            msg.senderNumber = contact.phoneNumber;
            msg.body         = ciphertext;
            msg.timestamp    = System.currentTimeMillis();
            msg.isRead       = 1;
            msg.direction    = Constants.DIRECTION_OUTGOING;
            msg.id = (int) mMessageDao.insert(msg);

            if (onInserted != null) onInserted.run();

            if (mAppContext != null) {
                dispatchSms(contact.phoneNumber, plainBody, msg.id);
            }
        });
    }

    /** Re-sends a failed outgoing message. */
    public void retryMessage(int messageId) {
        mExecutor.execute(() -> {
            Message msg = mMessageDao.findByIdSync(messageId);
            if (msg == null) return;
            mMessageDao.updateDirection(messageId, Constants.DIRECTION_OUTGOING);
            if (mAppContext != null) {
                SecretKey key = loadKey();
                if (key == null) return;
                String plainBody;
                try {
                    plainBody = CipherHelper.decrypt(msg.body, key);
                } catch (Exception e) {
                    return;
                }
                dispatchSms(msg.senderNumber, plainBody, messageId);
            }
        });
    }

    // ── SMS dispatch ──────────────────────────────────────────────────────────

    private void dispatchSms(@NonNull String toNumber, @NonNull String plainBody, int messageId) {
        SmsManager sm;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            sm = mAppContext.getSystemService(SmsManager.class);
        } else {
            sm = SmsManager.getDefault();
        }
        if (sm == null) return;

        Intent sentIntent = new Intent(Constants.ACTION_SMS_SENT);
        sentIntent.setClass(mAppContext, SmsSentReceiver.class);
        sentIntent.putExtra(Constants.EXTRA_MESSAGE_ID, messageId);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent sentPi = PendingIntent.getBroadcast(mAppContext, messageId, sentIntent, flags);

        ArrayList<String> parts = sm.divideMessage(plainBody);
        if (parts.size() == 1) {
            sm.sendTextMessage(toNumber, null, plainBody, sentPi, null);
        } else {
            ArrayList<PendingIntent> sentPis = new ArrayList<>(parts.size());
            for (int i = 0; i < parts.size(); i++) sentPis.add(sentPi);
            sm.sendMultipartTextMessage(toNumber, null, parts, sentPis, null);
        }
    }

    // ── Key helpers ───────────────────────────────────────────────────────────

    private SecretKey loadKey() {
        if (mTestKey != null) return mTestKey;
        try {
            return KeystoreManager.getOrCreateKey(Constants.DB_KEY_ALIAS);
        } catch (Exception e) {
            return null;
        }
    }

    @NonNull
    private String decrypt(@NonNull String ciphertext, SecretKey key) {
        if (key == null || ciphertext.isEmpty()) return "";
        try {
            return CipherHelper.decrypt(ciphertext, key);
        } catch (Exception e) {
            return "";
        }
    }
}