package com.shadowvault.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.shadowvault.models.CallLog;
import com.shadowvault.models.CallSummary;
import java.util.List;

@Dao
public interface CallLogDao {
    @Insert
    long insert(@NonNull CallLog callLog);

    @Update
    void update(@NonNull CallLog callLog);

    @Delete
    void delete(@NonNull CallLog callLog);

    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC")
    LiveData<List<CallLog>> getAll();

    @Query("SELECT * FROM call_logs WHERE id = :id")
    LiveData<CallLog> getById(int id);

    @Query("SELECT * FROM call_logs WHERE callType = :callType ORDER BY timestamp DESC")
    LiveData<List<CallLog>> getByType(@NonNull String callType);

    @Query("SELECT * FROM call_logs WHERE contactId = :contactId ORDER BY timestamp DESC")
    LiveData<List<CallLog>> getByContactId(int contactId);

    @Query("SELECT * FROM call_logs WHERE contactId = :contactId AND callType = :callType ORDER BY timestamp DESC")
    LiveData<List<CallLog>> getByContactIdAndType(int contactId, @NonNull String callType);

    /**
     * Per-contact aggregated summary for the Level 1 call log screen.
     * Uses SQLite bare-column behaviour on lastCallType and lastCallDuration
     * (the values come from the row that produced MAX(timestamp)).
     */
    @Query("SELECT c.id AS contactId, c.displayName, c.phoneNumber, " +
           "MAX(cl.timestamp) AS lastCallTimestamp, " +
           "cl.callType AS lastCallType, cl.durationSeconds AS lastCallDuration, " +
           "COUNT(cl.id) AS totalCallCount, " +
           "SUM(CASE WHEN cl.callType = 'INCOMING' THEN 1 ELSE 0 END) AS incomingCallCount, " +
           "SUM(CASE WHEN cl.callType = 'OUTGOING' THEN 1 ELSE 0 END) AS outgoingCallCount, " +
           "SUM(CASE WHEN cl.callType = 'MISSED'   THEN 1 ELSE 0 END) AS missedCallCount " +
           "FROM protected_contacts c " +
           "LEFT JOIN call_logs cl ON cl.contactId = c.id " +
           "GROUP BY c.id ORDER BY lastCallTimestamp DESC")
    LiveData<List<CallSummary>> getAllProtectedCallsSummary();

    @Query("UPDATE call_logs SET durationSeconds = :duration WHERE id = :id")
    void updateDuration(int id, int duration);

    @Query("DELETE FROM call_logs WHERE id = :id")
    void deleteById(int id);

    @Query("DELETE FROM call_logs WHERE contactId = :contactId")
    void deleteByContactId(int contactId);

    @Query("DELETE FROM call_logs")
    void deleteAll();

    /** Returns null if no Room entry has this system call log id. */
    @Nullable
    @Query("SELECT * FROM call_logs WHERE systemCallId = :systemCallId AND systemCallId != -1 LIMIT 1")
    CallLog findBySystemCallId(long systemCallId);
}
