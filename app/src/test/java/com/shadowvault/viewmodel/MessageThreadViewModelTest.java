package com.shadowvault.viewmodel;

import android.app.Application;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;

import com.shadowvault.data.local.ContactDao;
import com.shadowvault.models.Contact;
import com.shadowvault.repository.MessageRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MessageThreadViewModelTest {

    @Rule
    public InstantTaskExecutorRule mInstantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock MessageRepository mRepository;
    @Mock ContactDao mContactDao;
    private MessageThreadViewModel mViewModel;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        // getById(id) → a Contact carrying that id
        when(mContactDao.getById(anyInt())).thenAnswer(inv -> {
            int id = inv.getArgument(0);
            Contact c = new Contact();
            c.id = id;
            c.phoneNumber = "+25571200000" + id;
            return new MutableLiveData<>(c);
        });
        when(mRepository.getMessagesForContact(any(Contact.class)))
                .thenReturn(new MutableLiveData<>(Collections.emptyList()));

        Application mockApp = mock(Application.class);
        mViewModel = new MessageThreadViewModel(mockApp, mRepository, mContactDao);

        mViewModel.messages.observeForever(ignored -> {});
        mViewModel.contact.observeForever(ignored -> {});
    }

    @Test
    public void loadMessages_resolvesContactAndLoadsMessages() {
        mViewModel.loadMessages(42);
        verify(mContactDao).getById(42);
        verify(mRepository).getMessagesForContact(argThat(c -> c != null && c.id == 42));
    }

    @Test
    public void loadMessages_marksContactAsRead() {
        mViewModel.loadMessages(42);
        verify(mRepository).markAsRead(42);
    }

    @Test
    public void loadMessages_switchesToNewContact() {
        mViewModel.loadMessages(10);
        mViewModel.loadMessages(20);
        verify(mContactDao).getById(10);
        verify(mContactDao).getById(20);
        verify(mRepository).markAsRead(10);
        verify(mRepository).markAsRead(20);
        verify(mRepository).getMessagesForContact(argThat(c -> c != null && c.id == 10));
        verify(mRepository).getMessagesForContact(argThat(c -> c != null && c.id == 20));
    }

    @Test
    public void deleteMessage_delegatesToRepository() {
        mViewModel.deleteMessage(99);
        verify(mRepository).deleteMessage(99);
    }

    @Test
    public void retryMessage_delegatesToRepository() {
        mViewModel.retryMessage(7);
        verify(mRepository).retryMessage(7);
    }

    @Test
    public void deleteConversation_delegatesToRepository() {
        mViewModel.loadMessages(10); // sets contactId
        mViewModel.deleteConversation();
        verify(mRepository).deleteConversation(10);
    }
}