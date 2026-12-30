package com.shadowvault.repository;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Telephony;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.shadowvault.Constants;
import com.shadowvault.data.local.AppDatabase;
import com.shadowvault.data.local.CallLogDao;
import com.shadowvault.data.local.ContactDao;
import com.shadowvault.data.local.MessageDao;
import com.shadowvault.models.CallLog;
import com.shadowvault.models.Contact;
import com.shadowvault.models.Message;
import com.shadowvault.security.CipherHelper;
import com.shadowvault.security.KeystoreManager;
import com.shadowvault.utils.PhoneNumberUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.crypto.SecretKey;

public class ContactRepository {
    private static final String FS_CONTACTS     = "protected_contacts";
    private static final String FS_CONTACTS_SUB = "contacts";

    private static final String[] SMS_PROJECTION = {"_id", "address", "body", "date"};

    private final ContactDao mContactDao;
    private final MessageDao mMessageDao;
    private final CallLogDao mCallLogDao;
    private final FirebaseFirestore mFirestore;
    private final ExecutorService mExecutor;
    private final Context mAppContext;

    public ContactRepository(@NonNull Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        mContactDao  = db.contactDao();
        mMessageDao  = db.messageDao();
        mCallLogDao  = db.callLogDao();
        mFirestore   = FirebaseFirestore.getInstance();
        mExecutor    = Executors.newSingleThreadExecutor();
        mAppContext  = context.getApplicationContext();
    }

    @NonNull
    public LiveData<List<Contact>> getAllContacts() {
        return mContactDao.getAll();
    }

    public void addContact(@NonNull Contact contact) {
        mExecutor.execute(() -> {
            long id = mContactDao.insert(contact);
            contact.id = (int) id;
            syncToFirestore(contact);
            importExistingSmsHistory(contact);
            purgeContactSmsFromSystem(contact);   // copies live in the vault now — remove originals
            importExistingCallHistory(contact);
        });
    }

    public void removeContact(@NonNull Contact contact) {
        mExecutor.execute(() -> {
            mContactDao.delete(contact);
            deleteFromFirestore(contact);
        });
    }

    public void updateContact(@NonNull Contact contact) {
        mExecutor.execute(() -> {
            mContactDao.update(contact);
            syncToFirestore(contact);
        });
    }

    public void syncFromFirestore() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        mFirestore.collection(FS_CONTACTS)
                .document(user.getUid())
                .collection(FS_CONTACTS_SUB)
                .get()
                .addOnSuccessListener(snapshot -> mExecutor.execute(() -> {
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String phone = doc.getString("phone_number");
                        if (phone == null || phone.isEmpty()) continue;
                        if (mContactDao.findByPhoneNumber(phone) != null) continue;

                        Contact c = new Contact();
                        c.userId = user.getUid();
                        c.phoneNumber = phone;
                        c.displayName = doc.getString("display_name");
                        Long createdAt = doc.getLong("created_at");
                        c.createdAt = createdAt != null ? createdAt : 0L;
                        mContactDao.insert(c);
                    }
                }));
    }

    // ── SMS history import ────────────────────────────────────────────────────

    private void importExistingSmsHistory(@NonNull Contact contact) {
        importFromSmsUri(Uri.parse("content://sms/inbox"), contact, Constants.DIRECTION_INCOMING);
        importFromSmsUri(Uri.parse("content://sms/sent"),  contact, Constants.DIRECTION_OUTGOING);
    }

    private void importFromSmsUri(@NonNull Uri uri, @NonNull Contact contact,
                                   @NonNull String direction) {
        String e164  = contact.phoneNumber;
        String local = e164.startsWith("+255") ? "0" + e164.substring(4) : e164;

        String selection = "address=? OR address=?";
        String[] selectionArgs = {e164, local};

        SecretKey key;
        try {
            key = KeystoreManager.getOrCreateKey(Constants.DB_KEY_ALIAS);
        } catch (Exception e) {
            return;
        }

        try (Cursor cursor = mAppContext.getContentResolver().query(
                uri, SMS_PROJECTION, selection, selectionArgs, "date ASC")) {
            if (cursor == null) return;

            int idxId      = cursor.getColumnIndexOrThrow("_id");
            int idxAddress = cursor.getColumnIndexOrThrow("address");
            int idxBody    = cursor.getColumnIndexOrThrow("body");
            int idxDate    = cursor.getColumnIndexOrThrow("date");

            while (cursor.moveToNext()) {
                long smsId   = cursor.getLong(idxId);
                String addr  = cursor.getString(idxAddress);
                String body  = cursor.getString(idxBody);
                long date    = cursor.getLong(idxDate);

                if (mMessageDao.findBySystemSmsId(smsId) != null) continue;

                String encryptedBody;
                try {
                    encryptedBody = CipherHelper.encrypt(body != null ? body : "", key);
                } catch (Exception e) {
                    continue;
                }

                Message msg = new Message();
                msg.contactId    = contact.id;
                msg.senderNumber = PhoneNumberUtils.normalize(
                        addr != null ? addr : contact.phoneNumber, "TZ");
                msg.body         = encryptedBody;
                msg.timestamp    = date;
                msg.isRead       = 1;
                msg.direction    = direction;
                msg.systemSmsId  = smsId;
                mMessageDao.insert(msg);
            }
        }
    }

    /**
     * Deletes a protected contact's messages from the system SMS provider so they exist
     * only in the encrypted vault. Requires ShadowVault to be the default SMS app
     * (writing to the SMS provider is otherwise blocked); silently no-ops if it isn't.
     * Must run AFTER {@link #importExistingSmsHistory} so the copies are already in the vault.
     */
    private void purgeContactSmsFromSystem(@NonNull Contact contact) {
        String e164  = contact.phoneNumber;
        String local = e164.startsWith("+255") ? "0" + e164.substring(4) : e164;
        try {
            mAppContext.getContentResolver().delete(
                    Telephony.Sms.CONTENT_URI,
                    "address=? OR address=?",
                    new String[]{e164, local});
        } catch (Exception ignored) {
            // Not the default SMS app (or provider error) — leave system storage untouched.
        }
    }

    // ── Call history import ────────────────────────────────────────────────────

    private static final String[] CALL_PROJECTION = {
            android.provider.CallLog.Calls._ID,
            android.provider.CallLog.Calls.NUMBER,
            android.provider.CallLog.Calls.TYPE,
            android.provider.CallLog.Calls.DATE,
            android.provider.CallLog.Calls.DURATION
    };

    /** Backfills the system call log for this contact into the local (encrypted) Room DB. */
    private void importExistingCallHistory(@NonNull Contact contact) {
        String e164  = contact.phoneNumber;
        String local = e164.startsWith("+255") ? "0" + e164.substring(4) : e164;

        String selection = android.provider.CallLog.Calls.NUMBER + "=? OR "
                + android.provider.CallLog.Calls.NUMBER + "=?";
        String[] selectionArgs = {e164, local};

        try (Cursor cursor = mAppContext.getContentResolver().query(
                android.provider.CallLog.Calls.CONTENT_URI,
                CALL_PROJECTION, selection, selectionArgs,
                android.provider.CallLog.Calls.DATE + " ASC")) {
            if (cursor == null) return;

            int idxId   = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls._ID);
            int idxNum  = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls.NUMBER);
            int idxType = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls.TYPE);
            int idxDate = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls.DATE);
            int idxDur  = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls.DURATION);

            while (cursor.moveToNext()) {
                long sysId = cursor.getLong(idxId);
                if (mCallLogDao.findBySystemCallId(sysId) != null) continue;

                CallLog log = new CallLog();
                log.contactId       = contact.id;
                log.number          = PhoneNumberUtils.normalize(
                        cursor.getString(idxNum) != null
                                ? cursor.getString(idxNum) : contact.phoneNumber, "TZ");
                log.callType        = systemTypeToCallType(cursor.getInt(idxType));
                log.timestamp       = cursor.getLong(idxDate);
                log.durationSeconds = cursor.getInt(idxDur);
                log.systemCallId    = sysId;
                mCallLogDao.insert(log);
            }
        } catch (SecurityException ignored) {
            // READ_CALL_LOG not granted — skip backfill
        }
    }

    @NonNull
    private static String systemTypeToCallType(int sysType) {
        switch (sysType) {
            case android.provider.CallLog.Calls.OUTGOING_TYPE: return Constants.CALL_TYPE_OUTGOING;
            case android.provider.CallLog.Calls.MISSED_TYPE:   return Constants.CALL_TYPE_MISSED;
            default:                                           return Constants.CALL_TYPE_INCOMING;
        }
    }

    // ── Firestore sync ────────────────────────────────────────────────────────

    private void syncToFirestore(@NonNull Contact contact) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put("phone_number", contact.phoneNumber);
        data.put("display_name", contact.displayName);
        data.put("created_at",   contact.createdAt);

        mFirestore.collection(FS_CONTACTS)
                .document(user.getUid())
                .collection(FS_CONTACTS_SUB)
                .document(String.valueOf(contact.id))
                .set(data);
    }

    private void deleteFromFirestore(@NonNull Contact contact) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        mFirestore.collection(FS_CONTACTS)
                .document(user.getUid())
                .collection(FS_CONTACTS_SUB)
                .document(String.valueOf(contact.id))
                .delete();
    }
}