package com.shadowvault.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Aggregated call stats per protected contact. Returned by DAO GROUP BY query. */
public class CallSummary {
    public int contactId;
    @Nullable public String displayName;
    @NonNull public String phoneNumber = "";
    public long lastCallTimestamp;
    @NonNull public String lastCallType = "";
    public int lastCallDuration;
    public int totalCallCount;
    public int incomingCallCount;
    public int outgoingCallCount;
    public int missedCallCount;
}