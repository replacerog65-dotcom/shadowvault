package com.shadowvault.models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "call_logs",
        foreignKeys = @ForeignKey(
                entity = Contact.class,
                parentColumns = "id",
                childColumns = "contactId",
                onDelete = ForeignKey.CASCADE),
        indices = @Index("contactId"))
public class CallLog {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int contactId;
    @NonNull public String number = "";
    @NonNull public String callType = "";   // "INCOMING" | "OUTGOING" | "MISSED"
    public int durationSeconds;
    public long timestamp;

    /** Android CallLog.Calls._ID — -1 until reconciled with the system call log. */
    @ColumnInfo(defaultValue = "-1")
    public long systemCallId = -1;
}
