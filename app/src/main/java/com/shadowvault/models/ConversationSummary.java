package com.shadowvault.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class ConversationSummary {
    public int contactId;
    @Nullable public String displayName;
    @NonNull public String phoneNumber = "";
    @NonNull public String lastMessageBody = "";
    public long lastTimestamp;
    public int unreadCount;
    @NonNull public String lastDirection = "";
}
