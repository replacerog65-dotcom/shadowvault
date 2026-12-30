package com.shadowvault.repository;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;

import com.shadowvault.data.local.MessageDao;
import com.shadowvault.models.ConversationSummary;
import com.shadowvault.models.Message;
import com.shadowvault.security.CipherHelper;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.List;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

public class MessageRepositoryTest {

    @Rule
    public InstantTaskExecutorRule mInstantTaskExecutorRule = new InstantTaskExecutorRule();

    @Mock MessageDao mMessageDao;
    private SecretKey mKey;
    private MessageRepository mRepository;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        KeyGenerator gen = KeyGenerator.getInstance("AES");
        gen.init(256);
        mKey = gen.generateKey();
        mRepository = new MessageRepository(mMessageDao, mKey, Runnable::run);
    }

    @Test
    public void getTotalUnreadCount_delegatesToDao() {
        when(mMessageDao.getTotalUnreadCount()).thenReturn(new MutableLiveData<>(3));
        assertNotNull(mRepository.getTotalUnreadCount());
        verify(mMessageDao).getTotalUnreadCount();
    }

    @Test
    public void getConversations_decryptsLastMessageBody() throws Exception {
        String plain = "Hey, are you there?";
        String ciphertext = CipherHelper.encrypt(plain, mKey);

        ConversationSummary summary = new ConversationSummary();
        summary.contactId = 1;
        summary.displayName = "Alice";
        summary.phoneNumber = "+255712345678";
        summary.lastMessageBody = ciphertext;
        summary.lastTimestamp = 1_000_000L;
        summary.unreadCount = 0;

        MutableLiveData<List<ConversationSummary>> source =
                new MutableLiveData<>(Collections.singletonList(summary));
        when(mMessageDao.getConversationSummaries()).thenReturn(source);

        List<ConversationSummary>[] result = new List[1];
        mRepository.getConversations().observeForever(list -> result[0] = list);

        assertNotNull(result[0]);
        assertEquals(1, result[0].size());
        assertEquals(plain, result[0].get(0).lastMessageBody);
    }

    @Test
    public void getMessagesForContact_decryptsBody() throws Exception {
        String plain = "Test message body";
        String ciphertext = CipherHelper.encrypt(plain, mKey);

        Message message = new Message();
        message.id = 1;
        message.contactId = 42;
        message.senderNumber = "+255712345678";
        message.body = ciphertext;
        message.timestamp = 2_000_000L;
        message.isRead = 0;

        MutableLiveData<List<Message>> source =
                new MutableLiveData<>(Collections.singletonList(message));
        when(mMessageDao.getByContactId(42)).thenReturn(source);

        com.shadowvault.models.Contact contact = new com.shadowvault.models.Contact();
        contact.id = 42;
        contact.phoneNumber = "+255712345678";

        List<Message>[] result = new List[1];
        // Test constructor leaves mAppContext null, so no system-SMS merge runs (vault only).
        mRepository.getMessagesForContact(contact).observeForever(list -> result[0] = list);

        assertNotNull(result[0]);
        assertEquals(1, result[0].size());
        assertEquals(plain, result[0].get(0).body);
    }

    @Test
    public void markAsRead_delegatesToDao() {
        mRepository.markAsRead(10);
        verify(mMessageDao).markAsRead(10);
    }

    @Test
    public void deleteMessage_delegatesToDao() {
        mRepository.deleteMessage(5);
        verify(mMessageDao).deleteById(5);
    }

    @Test
    public void deleteConversation_delegatesToDao() {
        mRepository.deleteConversation(3);
        verify(mMessageDao).deleteByContactId(3);
    }

    @Test
    public void sendMessage_insertsEncryptedMessageWithCorrectFields() throws Exception {
        String plaintext = "Hello, secret!";
        int contactId = 42;
        String toNumber = "+255712345678";

        com.shadowvault.models.Contact contact = new com.shadowvault.models.Contact();
        contact.id = contactId;
        contact.phoneNumber = toNumber;

        mRepository.sendMessage(contact, plaintext, () -> {});

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(mMessageDao).insert(captor.capture());
        Message inserted = captor.getValue();

        assertEquals(toNumber, inserted.senderNumber);
        assertEquals(com.shadowvault.Constants.DIRECTION_OUTGOING, inserted.direction);
        assertEquals(1, inserted.isRead);
        assertEquals(contactId, inserted.contactId);
        assertEquals(plaintext, CipherHelper.decrypt(inserted.body, mKey));
    }

    @Test
    public void getConversations_nullBodyReturnedAsEmpty() throws Exception {
        ConversationSummary summary = new ConversationSummary();
        summary.contactId = 2;
        summary.lastMessageBody = "";   // empty ciphertext
        summary.displayName = "Bob";
        summary.phoneNumber = "+255712000000";

        MutableLiveData<List<ConversationSummary>> source =
                new MutableLiveData<>(Collections.singletonList(summary));
        when(mMessageDao.getConversationSummaries()).thenReturn(source);

        List<ConversationSummary>[] result = new List[1];
        mRepository.getConversations().observeForever(list -> result[0] = list);

        assertNotNull(result[0]);
        assertEquals("", result[0].get(0).lastMessageBody);
    }
}