package com.shadowvault.receivers;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Handler;
import android.os.Looper;
import android.provider.CallLog.Calls;
import android.telephony.TelephonyManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.shadowvault.Constants;
import com.shadowvault.data.local.AppDatabase;
import com.shadowvault.models.CallLog;
import com.shadowvault.models.Contact;
import com.shadowvault.utils.PhoneNumberUtils;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class CallReceiver extends BroadcastReceiver {
    private static final ExecutorService sExecutor = Executors.newCachedThreadPool();
    private static final Handler sHandler = new Handler(Looper.getMainLooper());

    // State machine — static so state persists across onReceive calls
    private static String sLastState = TelephonyManager.EXTRA_STATE_IDLE;
    private static String sIncomingNumber = null;
    private static long sCallStartTime = 0;
    private static boolean sIsIncoming = false;

    @Override
    public void onReceive(@NonNull Context context, @NonNull Intent intent) {
        String action = intent.getAction();
        if (TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(action)) {
            handlePhoneState(context, intent);
        } else if (Intent.ACTION_NEW_OUTGOING_CALL.equals(action)) {
            handleOutgoingCall(intent);
        }
    }

    private static synchronized void handleOutgoingCall(@NonNull Intent intent) {
        String number = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER);
        if (number != null) {
            sIncomingNumber = number;
            sIsIncoming = false;
        }
    }

    private static synchronized void handlePhoneState(@NonNull Context context,
                                                       @NonNull Intent intent) {
        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        if (state == null) return;

        if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
            String number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
            if (number != null) {
                sIncomingNumber = number;
                sIsIncoming = true;
            }

        } else if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(state)) {
            if (TelephonyManager.EXTRA_STATE_RINGING.equals(sLastState)
                    || TelephonyManager.EXTRA_STATE_IDLE.equals(sLastState)) {
                sCallStartTime = System.currentTimeMillis();
            }

        } else if (TelephonyManager.EXTRA_STATE_IDLE.equals(state)) {
            final String number     = sIncomingNumber;
            final boolean wasIncoming = sIsIncoming;
            final long startTime    = sCallStartTime;
            final boolean connected = TelephonyManager.EXTRA_STATE_OFFHOOK.equals(sLastState);

            sIncomingNumber = null;
            sCallStartTime  = 0;
            sIsIncoming     = false;

            if (number == null) { sLastState = state; return; }

            String normalizedNumber = PhoneNumberUtils.normalize(number, "TZ");
            String callType;
            if (!connected && wasIncoming) {
                callType = Constants.CALL_TYPE_MISSED;
            } else if (wasIncoming) {
                callType = Constants.CALL_TYPE_INCOMING;
            } else {
                callType = Constants.CALL_TYPE_OUTGOING;
            }

            long callTimestamp = startTime > 0 ? startTime : System.currentTimeMillis();

            // All call types: wait for system call log to settle, then read _ID + duration
            sHandler.postDelayed(
                    () -> syncWithSystemLog(context, normalizedNumber, callType,
                                            callTimestamp, startTime),
                    Constants.CALL_DURATION_READ_DELAY_MS);
        }

        sLastState = state;
    }

    /** Reads the system call log entry, then stores to Room (with dedup guard). */
    private static void syncWithSystemLog(@NonNull Context context,
                                           @NonNull String normalizedNumber,
                                           @NonNull String callType,
                                           long callTimestamp,
                                           long startTime) {
        long[] entry = readSystemLogEntry(context, normalizedNumber, callTimestamp);
        long sysId   = entry[0];
        int duration = (int) entry[1];

        // Fallback duration from wall clock for non-missed calls
        if (duration <= 0 && startTime > 0 && !Constants.CALL_TYPE_MISSED.equals(callType)) {
            duration = (int) ((System.currentTimeMillis() - startTime) / 1000);
        }

        logCallIfProtected(context, normalizedNumber, callType, callTimestamp, duration, sysId);
    }

    /**
     * Queries the system call log for the entry closest to callTimestamp.
     * @return [_ID, durationSeconds]; both -1 if not found or no permission.
     */
    private static long[] readSystemLogEntry(@NonNull Context context,
                                              @NonNull String normalizedNumber,
                                              long callTimestamp) {
        ContentResolver cr = context.getContentResolver();
        String[] projection = {Calls._ID, Calls.DURATION};
        String selection = Calls.NUMBER + " = ? AND " + Calls.DATE + " > ?";
        String[] args = {
                normalizedNumber,
                String.valueOf(callTimestamp - 15_000)
        };
        try (Cursor cursor = cr.query(Calls.CONTENT_URI, projection, selection, args,
                Calls.DATE + " DESC LIMIT 1")) {
            if (cursor != null && cursor.moveToFirst()) {
                return new long[]{cursor.getLong(0), cursor.getLong(1)};
            }
        } catch (SecurityException ignored) {}
        return new long[]{-1L, 0L};
    }

    private static void logCallIfProtected(@NonNull Context context,
                                            @NonNull String normalizedNumber,
                                            @NonNull String callType,
                                            long timestamp,
                                            int durationSeconds,
                                            long sysId) {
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
            completed = latch.await(Constants.CALL_LOOKUP_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            completed = false;
        }

        if (!completed || !matched.get()) return;

        Contact contact = foundContact.get();
        sExecutor.execute(() -> {
            // Deduplication: skip if this system call log entry is already stored
            if (sysId > 0 && db.callLogDao().findBySystemCallId(sysId) != null) return;

            CallLog log = new CallLog();
            log.contactId       = contact.id;
            log.number          = normalizedNumber;
            log.callType        = callType;
            log.timestamp       = timestamp;
            log.durationSeconds = durationSeconds;
            log.systemCallId    = sysId;
            db.callLogDao().insert(log);

            deleteFromSystemCallLog(context, normalizedNumber, timestamp);
        });
    }

    private static void deleteFromSystemCallLog(@NonNull Context context,
                                                 @NonNull String number,
                                                 long timestamp) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG)
                != PackageManager.PERMISSION_GRANTED) return;
        String selection = Calls.NUMBER + " = ? AND "
                + Calls.DATE + " BETWEEN ? AND ?";
        String[] args = {
                number,
                String.valueOf(timestamp - 15_000),
                String.valueOf(timestamp + 15_000)
        };
        try {
            context.getContentResolver().delete(Calls.CONTENT_URI, selection, args);
        } catch (SecurityException ignored) {}
    }
}