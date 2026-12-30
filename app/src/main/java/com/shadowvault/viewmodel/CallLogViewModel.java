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
import com.shadowvault.models.CallSummary;
import com.shadowvault.repository.CallLogRepository;
import java.util.ArrayList;
import java.util.List;

public class CallLogViewModel extends AndroidViewModel {

    private final CallLogRepository mRepository;
    /** null = All; "MISSED" = missed-only. Other type strings unused at Level 1. */
    private final MutableLiveData<String> mFilter = new MutableLiveData<>(null);

    /** Per-contact summary list for the Level 1 screen. */
    public final LiveData<List<CallSummary>> callSummaries;

    public CallLogViewModel(@NonNull Application application) {
        super(application);
        mRepository = new CallLogRepository(
                AppDatabase.getInstance(application).callLogDao(), application);
        callSummaries = buildSummaries();
    }

    CallLogViewModel(@NonNull Application application, @NonNull CallLogRepository repository) {
        super(application);
        mRepository = repository;
        callSummaries = buildSummaries();
    }

    private LiveData<List<CallSummary>> buildSummaries() {
        return Transformations.switchMap(mFilter, filter ->
            Transformations.map(mRepository.getAllProtectedCallsSummary(), all -> {
                if (all == null) return null;
                if (filter == null) return all;
                // In-memory filter: keep only contacts with missed calls
                List<CallSummary> out = new ArrayList<>();
                for (CallSummary s : all) {
                    if (s.missedCallCount > 0) out.add(s);
                }
                return out;
            }));
    }

    /** @param filter null = All; {@link Constants#CALL_TYPE_MISSED} = Missed only. */
    public void setFilter(@Nullable String filter) {
        mFilter.setValue(filter);
    }

    public void deleteAllForContact(int contactId) {
        mRepository.deleteByContactId(contactId);
    }

    public void deleteCallLog(int id) {
        mRepository.deleteById(id);
    }

    public void deleteAll() {
        mRepository.deleteAll();
    }
}