package com.shadowvault.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "protected_contacts")
public class Contact {
    @PrimaryKey(autoGenerate = true)
    public int id;
    @NonNull public String userId = "";
    @NonNull public String phoneNumber = "";
    @Nullable public String displayName;
    public long createdAt;
}
