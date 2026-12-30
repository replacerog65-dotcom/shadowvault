package com.shadowvault.models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import com.shadowvault.Constants;

@Entity(
        tableName = "messages",
        foreignKeys = @ForeignKey(
                entity = Contact.class,
                parentColumns = "id",
                childColumns = "contactId",
                onDelete = ForeignKey.CASCADE),
        indices = @Index("contactId"))
public class Message {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int contactId;
    @NonNull public String senderNumber = "";   // always the remote party's number
    @NonNull public String body = "";            // AES-256 encrypted before insert
    public long timestamp;
    public int isRead = 0;

    @NonNull
    @ColumnInfo(defaultValue = "INCOMING")
    public String direction = Constants.DIRECTION_INCOMING;

    /** System SMS content-provider _id; -1 until resolved from the sent box. */
    @ColumnInfo(defaultValue = "-1")
    public long systemSmsId = -1;
}
