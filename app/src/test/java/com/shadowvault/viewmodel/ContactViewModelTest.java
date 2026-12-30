package com.shadowvault.viewmodel;

import android.app.Application;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;

import com.shadowvault.models.Contact;
import com.shadowvault.repository.ContactRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ContactViewModelTest {

    @Rule
    public InstantTaskExecutorRule mInstantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock ContactRepository mRepository;
    private MutableLiveData<List<Contact>> mContactsLiveData;
    private ContactViewModel mViewModel;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        mContactsLiveData = new MutableLiveData<>();
        when(mRepository.getAllContacts()).thenReturn(mContactsLiveData);

        Application mockApp = mock(Application.class);
        mViewModel = new ContactViewModel(mockApp, mRepository);
        // Activate the MediatorLiveData so source observers fire
        mViewModel.getUiState().observeForever(ignored -> {});
    }

    @Test
    public void initialUiState_isLoading() {
        // Before mContactsLiveData emits anything, state must be LOADING
        assertEquals(ContactViewModel.UiState.LOADING, mViewModel.getUiState().getValue());
    }

    @Test
    public void uiState_whenContactsIsNull_isLoading() {
        mContactsLiveData.setValue(null);
        assertEquals(ContactViewModel.UiState.LOADING, mViewModel.getUiState().getValue());
    }

    @Test
    public void uiState_whenContactsIsEmpty_isEmpty() {
        mContactsLiveData.setValue(Collections.emptyList());
        assertEquals(ContactViewModel.UiState.EMPTY, mViewModel.getUiState().getValue());
    }

    @Test
    public void uiState_whenContactsIsNonEmpty_isSuccess() {
        Contact c = new Contact();
        c.phoneNumber = "+255712345678";
        mContactsLiveData.setValue(Collections.singletonList(c));
        assertEquals(ContactViewModel.UiState.SUCCESS, mViewModel.getUiState().getValue());
    }

    @Test
    public void uiState_transitionsFromSuccessToEmpty_whenContactsCleared() {
        Contact c = new Contact();
        c.phoneNumber = "+255712345678";
        mContactsLiveData.setValue(Collections.singletonList(c));
        assertEquals(ContactViewModel.UiState.SUCCESS, mViewModel.getUiState().getValue());

        mContactsLiveData.setValue(Collections.emptyList());
        assertEquals(ContactViewModel.UiState.EMPTY, mViewModel.getUiState().getValue());
    }

    @Test
    public void removeContact_delegatesToRepository() {
        Contact c = new Contact();
        c.id = 5;
        c.phoneNumber = "+255712345678";
        mViewModel.removeContact(c);
        verify(mRepository).removeContact(c);
    }

    @Test
    public void getContacts_returnsSameSourceAsRepository() {
        assertEquals(mContactsLiveData, mViewModel.getContacts());
    }
}