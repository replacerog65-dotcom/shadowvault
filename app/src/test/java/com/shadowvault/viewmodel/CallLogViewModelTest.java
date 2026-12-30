package com.shadowvault.viewmodel;

import android.app.Application;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;

import com.shadowvault.Constants;
import com.shadowvault.models.CallSummary;
import com.shadowvault.repository.CallLogRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CallLogViewModelTest {

    @Rule
    public InstantTaskExecutorRule mInstantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock CallLogRepository mRepository;
    private CallLogViewModel mViewModel;

    private CallSummary withMissed;   // has 3 missed calls
    private CallSummary withoutMissed; // 0 missed calls

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        withMissed = new CallSummary();
        withMissed.contactId = 1;
        withMissed.missedCallCount = 3;
        withMissed.totalCallCount = 10;

        withoutMissed = new CallSummary();
        withoutMissed.contactId = 2;
        withoutMissed.missedCallCount = 0;
        withoutMissed.totalCallCount = 5;

        MutableLiveData<List<CallSummary>> summaries =
                new MutableLiveData<>(Arrays.asList(withMissed, withoutMissed));
        when(mRepository.getAllProtectedCallsSummary()).thenReturn(summaries);

        Application mockApp = mock(Application.class);
        mViewModel = new CallLogViewModel(mockApp, mRepository);
    }

    @Test
    public void callSummaries_isNotNull() {
        assertNotNull(mViewModel.callSummaries);
    }

    @Test
    public void defaultFilter_null_returnsAllSummaries() {
        List<CallSummary>[] result = new List[1];
        mViewModel.callSummaries.observeForever(list -> result[0] = list);
        assertNotNull(result[0]);
        assertEquals(2, result[0].size());
    }

    @Test
    public void filterMissed_returnsOnlyContactsWithMissedCalls() {
        List<CallSummary>[] result = new List[1];
        mViewModel.callSummaries.observeForever(list -> result[0] = list);
        mViewModel.setFilter(Constants.CALL_TYPE_MISSED);
        assertNotNull(result[0]);
        assertEquals(1, result[0].size());
        assertEquals(1, result[0].get(0).contactId);
    }

    @Test
    public void deleteAllForContact_delegatesToRepository() {
        mViewModel.deleteAllForContact(9);
        verify(mRepository).deleteByContactId(9);
    }

    @Test
    public void deleteCallLog_delegatesToRepository() {
        mViewModel.deleteCallLog(7);
        verify(mRepository).deleteById(7);
    }

    @Test
    public void deleteAll_delegatesToRepository() {
        mViewModel.deleteAll();
        verify(mRepository).deleteAll();
    }
}
