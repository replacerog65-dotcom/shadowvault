package com.shadowvault.repository;

import androidx.lifecycle.MutableLiveData;

import com.shadowvault.data.local.CallLogDao;
import com.shadowvault.models.CallLog;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;

import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CallLogRepositoryTest {

    @Mock CallLogDao mCallLogDao;
    private CallLogRepository mRepository;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        when(mCallLogDao.getAll()).thenReturn(new MutableLiveData<>(Collections.emptyList()));
        when(mCallLogDao.getByType(anyString())).thenReturn(new MutableLiveData<>(Collections.emptyList()));
        // Use a direct executor so background tasks run synchronously in tests
        mRepository = new CallLogRepository(mCallLogDao, Runnable::run);
    }

    @Test
    public void getAll_returnsNonNullLiveData() {
        assertNotNull(mRepository.getAll());
    }

    @Test
    public void getAll_delegatesToDao() {
        mRepository.getAll();
        verify(mCallLogDao).getAll();
    }

    @Test
    public void getByType_delegatesToDao() {
        mRepository.getByType("INCOMING");
        verify(mCallLogDao).getByType("INCOMING");
    }

    @Test
    public void insert_delegatesToDao() {
        CallLog log = new CallLog();
        mRepository.insert(log);
        verify(mCallLogDao).insert(log);
    }

    @Test
    public void updateDuration_delegatesToDao() {
        mRepository.updateDuration(7, 45);
        verify(mCallLogDao).updateDuration(7, 45);
    }

    @Test
    public void deleteById_delegatesToDao() {
        mRepository.deleteById(3);
        verify(mCallLogDao).deleteById(3);
    }

    @Test
    public void deleteAll_delegatesToDao() {
        mRepository.deleteAll();
        verify(mCallLogDao).deleteAll();
    }
}