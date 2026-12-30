package com.shadowvault.repository;

import android.content.Context;
import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.shadowvault.Constants;
import com.shadowvault.data.local.CallLogDao;
import com.shadowvault.models.CallLog;
import com.shadowvault.models.CallSummary;
import com.shadowvault.models.Contact;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class CallLogRepository {

    private static final long DEDUP_WINDOW_MS = 2_000L;

    private final CallLogDao mCallLogDao;
    private final Executor mExecutor;
    @Nullable private final Context mAppContext;

    public CallLogRepository(@NonNull CallLogDao callLogDao, @NonNull Context context) {
        mCallLogDao  = callLogDao;
        mExecutor    = Executors.newSingleThreadExecutor();
        mAppContext  = context.getApplicationContext();
    }

    CallLogRepository(@NonNull CallLogDao callLogDao, @NonNull Executor executor) {
        mCallLogDao = callLogDao;
        mExecutor   = executor;
        mAppContext = null;
    }

    // ── Level 1: per-contact summaries ───────────────────────────────────────

    @NonNull
    public LiveData<List<CallSummary>> getAllProtectedCallsSummary() {
        return mCallLogDao.getAllProtectedCallsSummary();
    }

    // ── Level 2: per-call list (Room + system log merged) ─────────────────────

    @NonNull
    public LiveData<List<CallLog>> getCallsForContact(@NonNull Contact contact,
                                                       @Nullable String callType) {
        LiveData<List<CallLog>> roomSource = callType == null
                ? mCallLogDao.getByContactId(contact.id)
                : mCallLogDao.getByContactIdAndType(contact.id, callType);

        return Transformations.switchMap(roomSource, roomList -> {
            if (mAppContext == null) {
                return new MutableLiveData<>(roomList != null ? roomList : Collections.emptyList());
            }
            MutableLiveData<List<CallLog>> result = new MutableLiveData<>();
            mExecutor.execute(() ->
                    result.postValue(mergeWithSystemLog(roomList, contact, callType)));
            return result;
        });
    }

    // ── Legacy / shared methods ───────────────────────────────────────────────

    @NonNull public LiveData<List<CallLog>> getAll()                   { return mCallLogDao.getAll(); }
    @NonNull public LiveData<List<CallLog>> getByType(@NonNull String t) { return mCallLogDao.getByType(t); }

    public void insert(@NonNull CallLog callLog) {
        mExecutor.execute(() -> mCallLogDao.insert(callLog));
    }

    public void updateDuration(int id, int durationSeconds) {
        mExecutor.execute(() -> mCallLogDao.updateDuration(id, durationSeconds));
    }

    public void deleteById(int id) {
        mExecutor.execute(() -> mCallLogDao.deleteById(id));
    }

    public void deleteByContactId(int contactId) {
        mExecutor.execute(() -> mCallLogDao.deleteByContactId(contactId));
    }

    public void deleteAll() {
        mExecutor.execute(mCallLogDao::deleteAll);
    }

    // ── System call log merge ─────────────────────────────────────────────────

    @WorkerThread
    @NonNull
    private List<CallLog> mergeWithSystemLog(@Nullable List<CallLog> roomList,
                                              @NonNull Contact contact,
                                              @Nullable String filterType) {
        List<CallLog> combined = new ArrayList<>(
                roomList != null ? roomList : Collections.emptyList());

        // Build timestamp set for duplicate suppression
        Set<Long> roomTimestamps = new HashSet<>();
        if (roomList != null) {
            for (CallLog cl : roomList) roomTimestamps.add(cl.timestamp);
        }

        String normalized = contact.phoneNumber;
        String local = normalized.startsWith("+255")
                ? "0" + normalized.substring(4) : normalized;

        String[] projection = {
                android.provider.CallLog.Calls._ID,
                android.provider.CallLog.Calls.NUMBER,
                android.provider.CallLog.Calls.TYPE,
                android.provider.CallLog.Calls.DATE,
                android.provider.CallLog.Calls.DURATION
        };

        StringBuilder sel = new StringBuilder(
                android.provider.CallLog.Calls.NUMBER + "=? OR " +
                android.provider.CallLog.Calls.NUMBER + "=?");
        List<String> args = new ArrayList<>();
        args.add(normalized);
        args.add(local);

        if (filterType != null) {
            int sysType = callTypeToSystem(filterType);
            if (sysType > 0) {
                sel.append(" AND ").append(android.provider.CallLog.Calls.TYPE).append("=?");
                args.add(String.valueOf(sysType));
            }
        }

        try (Cursor cursor = mAppContext.getContentResolver().query(
                android.provider.CallLog.Calls.CONTENT_URI,
                projection,
                sel.toString(),
                args.toArray(new String[0]),
                android.provider.CallLog.Calls.DATE + " DESC")) {
            if (cursor == null) return sortDesc(combined);

            int idxId   = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls._ID);
            int idxNum  = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls.NUMBER);
            int idxType = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls.TYPE);
            int idxDate = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls.DATE);
            int idxDur  = cursor.getColumnIndexOrThrow(android.provider.CallLog.Calls.DURATION);

            while (cursor.moveToNext()) {
                long sysId = cursor.getLong(idxId);
                long date  = cursor.getLong(idxDate);

                if (isDuplicate(roomTimestamps, date)) continue;

                CallLog cl = new CallLog();
                cl.id             = (int) (-sysId); // virtual negative id for system-only entries
                cl.contactId      = contact.id;
                cl.number         = cursor.getString(idxNum);
                cl.callType       = systemTypeToCallType(cursor.getInt(idxType));
                cl.timestamp      = date;
                cl.durationSeconds = cursor.getInt(idxDur);
                cl.systemCallId   = sysId;
                combined.add(cl);
            }
        } catch (SecurityException ignored) {}

        return sortDesc(combined);
    }

    private static boolean isDuplicate(@NonNull Set<Long> roomTimestamps, long sysDate) {
        for (long ts : roomTimestamps) {
            if (Math.abs(ts - sysDate) < DEDUP_WINDOW_MS) return true;
        }
        return false;
    }

    @NonNull
    private static List<CallLog> sortDesc(@NonNull List<CallLog> list) {
        Collections.sort(list, (a, b) -> Long.compare(b.timestamp, a.timestamp));
        return list;
    }

    @NonNull
    static String systemTypeToCallType(int sysType) {
        switch (sysType) {
            case android.provider.CallLog.Calls.INCOMING_TYPE: return Constants.CALL_TYPE_INCOMING;
            case android.provider.CallLog.Calls.OUTGOING_TYPE: return Constants.CALL_TYPE_OUTGOING;
            case android.provider.CallLog.Calls.MISSED_TYPE:   return Constants.CALL_TYPE_MISSED;
            default: return Constants.CALL_TYPE_INCOMING;
        }
    }

    private static int callTypeToSystem(@NonNull String callType) {
        switch (callType) {
            case Constants.CALL_TYPE_INCOMING: return android.provider.CallLog.Calls.INCOMING_TYPE;
            case Constants.CALL_TYPE_OUTGOING: return android.provider.CallLog.Calls.OUTGOING_TYPE;
            case Constants.CALL_TYPE_MISSED:   return android.provider.CallLog.Calls.MISSED_TYPE;
            default: return 0;
        }
    }
}