package com.shadowvault.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.shadowvault.Constants;
import com.shadowvault.data.local.AppDatabase;
import com.shadowvault.data.local.ContactDao;
import com.shadowvault.models.CallLog;
import com.shadowvault.models.CallSummary;
import com.shadowvault.models.Contact;
import com.shadowvault.repository.CallLogRepository;
import java.util.Collections;
import java.util.List;

public class ContactCallHistoryViewModel extends AndroidViewModel {

    private final CallLogRepository mRepository;
    private final MutableLiveData<Integer> mContactId = new MutableLiveData<>();
    private final MutableLiveData<String> mFilter = new MutableLiveData<>(null);

    public final LiveData<Contact> contact;
    public final LiveData<List<CallLog>> calls;
    public final LiveData<CallSummary> summary;

    public ContactCallHistoryViewModel(@NonNull Application application) {
        super(application);
        ContactDao contactDao = AppDatabase.getInstance(application).contactDao();
        mRepository = new CallLogRepository(
                AppDatabase.getInstance(application).callLogDao(), application);
        contact = Transformations.switchMap(mContactId, contactDao::getById);
        calls   = buildCalls();
        summary = buildSummary();
    }

    ContactCallHistoryViewModel(@NonNull Application application,
                                @NonNull CallLogRepository repository,
                                @NonNull ContactDao contactDao) {
        super(application);
        mRepository = repository;
        contact = Transformations.switchMap(mContactId, contactDao::getById);
        calls   = buildCalls();
        summary = buildSummary();
    }

    private LiveData<List<CallLog>> buildCalls() {
        // Re-query whenever the resolved contact OR the active filter changes.
        return Transformations.switchMap(contact, c -> {
            if (c == null) return new MutableLiveData<>(Collections.emptyList());
            return Transformations.switchMap(mFilter, f -> mRepository.getCallsForContact(c, f));
        });
    }

    private LiveData<CallSummary> buildSummary() {
        // Stats are always the full breakdown — derived from the unfiltered call list.
        LiveData<List<CallLog>> allCalls = Transformations.switchMap(contact, c -> {
            if (c == null) return new MutableLiveData<>(Collections.emptyList());
            return mRepository.getCallsForContact(c, null);
        });
        return Transformations.map(allCalls, callList -> {
            Contact c = contact.getValue();
            if (callList == null || c == null) return null;
            CallSummary s = new CallSummary();
            s.contactId   = c.id;
            s.displayName = c.displayName;
            s.phoneNumber = c.phoneNumber;
            s.totalCallCount = callList.size();
            long maxTs = 0;
            for (CallLog call : callList) {
                if (call.timestamp > maxTs) {
                    maxTs = call.timestamp;
                    s.lastCallTimestamp = call.timestamp;
                    s.lastCallType      = call.callType;
                    s.lastCallDuration  = call.durationSeconds;
                }
                switch (call.callType) {
                    case Constants.CALL_TYPE_INCOMING: s.incomingCallCount++; break;
                    case Constants.CALL_TYPE_OUTGOING: s.outgoingCallCount++; break;
                    case Constants.CALL_TYPE_MISSED:   s.missedCallCount++;   break;
                }
            }
            return s;
        });
    }

    public void loadContact(int contactId) {
        mContactId.setValue(contactId);
    }

    public void setFilter(@Nullable String callType) {
        mFilter.setValue(callType);
    }

    public void deleteCallLog(int id) {
        mRepository.deleteById(id);
    }

    public void deleteAll() {
        Integer id = mContactId.getValue();
        if (id != null) mRepository.deleteByContactId(id);
    }
}
