package com.shadowvault.utils;

import androidx.lifecycle.MutableLiveData;

/** Process-wide event bus for SMS send failures. SmsSentReceiver posts; ViewModel observes. */
public final class SendEvents {
    public static final MutableLiveData<Void> SEND_FAILURE = new MutableLiveData<>();
    private SendEvents() {}
}