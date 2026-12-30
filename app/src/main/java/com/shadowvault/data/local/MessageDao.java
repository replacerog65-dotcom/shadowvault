package com.shadowvault.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.shadowvault.models.ConversationSummary;
import com.shadowvault.models.Message;
import java.util.List;

@Dao
public interface MessageDao {
    @Insert
    long insert(@NonNull Message message);

    @Update
    void update(@NonNull Message message);

    @Delete
    void delete(@NonNull Message message);

    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    LiveData<List<Message>> getAll();

    @Query("SELECT * FROM messages WHERE id = :id")
    LiveData<Message> getById(int id);

    @Query("SELECT * FROM messages WHERE contactId = :contactId ORDER BY timestamp ASC")
    LiveData<List<Message>> getByContactId(int contactId);

    @Query("SELECT c.id AS contactId, c.displayName, c.phoneNumber, " +
           "m.body AS lastMessageBody, MAX(m.timestamp) AS lastTimestamp, " +
           "SUM(CASE WHEN m.isRead = 0 THEN 1 ELSE 0 END) AS unreadCount, " +
           "m.direction AS lastDirection " +
           "FROM protected_contacts c " +
           "LEFT JOIN messages m ON m.contactId = c.id " +
           "GROUP BY c.id " +
           "ORDER BY lastTimestamp DESC")
    LiveData<List<ConversationSummary>> getConversationSummaries();

    @Query("SELECT COUNT(*) FROM messages WHERE isRead = 0")
    LiveData<Integer> getTotalUnreadCount();

    @Query("UPDATE messages SET isRead = 1 WHERE contactId = :contactId AND isRead = 0")
    void markAsRead(int contactId);

    @Query("DELETE FROM messages WHERE id = :messageId")
    void deleteById(int messageId);

    @Query("DELETE FROM messages WHERE contactId = :contactId")
    void deleteByContactId(int contactId);

    @Query("DELETE FROM messages")
    void deleteAll();

    @Nullable
    @Query("SELECT * FROM messages WHERE id = :id")
    Message findByIdSync(int id);

    /** Returns null if no message with this system SMS id exists. */
    @Nullable
    @Query("SELECT * FROM messages WHERE systemSmsId = :smsId AND systemSmsId != -1 LIMIT 1")
    Message findBySystemSmsId(long smsId);

    /**
     * Finds the most recent OUTGOING message for a contact whose systemSmsId is still -1
     * (i.e. sent via ShadowVault but not yet reconciled with the content provider).
     * Used by SentSmsObserver to patch the id instead of inserting a duplicate.
     */
    @Nullable
    @Query("SELECT * FROM messages " +
           "WHERE contactId = :contactId AND direction = 'OUTGOING' " +
           "AND systemSmsId = -1 AND timestamp >= :since " +
           "ORDER BY timestamp DESC LIMIT 1")
    Message findPendingOutgoing(int contactId, long since);

    @Query("UPDATE messages SET systemSmsId = :smsId WHERE id = :id")
    void updateSystemSmsId(int id, long smsId);

    @Query("UPDATE messages SET direction = :direction WHERE id = :id")
    void updateDirection(int id, @NonNull String direction);
}