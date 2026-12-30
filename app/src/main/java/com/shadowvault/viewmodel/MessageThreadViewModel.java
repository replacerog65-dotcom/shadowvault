package com.shadowvault.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.shadowvault.data.local.AppDatabase;
import com.shadowvault.data.local.ContactDao;
import com.shadowvault.models.Contact;
import com.shadowvault.models.Message;
import com.shadowvault.repository.MessageRepository;
import com.shadowvault.utils.SendEvents;
import com.shadowvault.utils.SingleLiveEvent;
import java.util.List;

public class MessageThreadViewModel extends AndroidViewModel {

    public enum SendResult { SENDING, SUCCESS, FAILED }

    private final MessageRepository mRepository;
    private final MutableLiveData<Integer> mContactId = new MutableLiveData<>();

    public final LiveData<List<Message>> messages;
    public final LiveData<Contact> contact;

    private final SingleLiveEvent<SendResult> mSendResult = new SingleLiveEvent<>();
    public final LiveData<SendResult> sendResult = mSendResult;
    public final LiveData<Void> sendFailure = SendEvents.SEND_FAILURE;

    public MessageThreadViewModel(@NonNull Application application) {
        super(application);
        mRepository = new MessageRepository(application);
        contact = Transformations.switchMap(mContactId,
                id -> AppDatabase.getInstance(application).contactDao().getById(id));
        messages = buildMessages();
    }

    MessageThreadViewModel(@NonNull Application application,
                           @NonNull MessageRepository repository,
                           @NonNull ContactDao contactDao) {
        super(application);
        mRepository = repository;
        contact = Transformations.switchMap(mContactId, contactDao::getById);
        messages = buildMessages();
    }

    private LiveData<List<Message>> buildMessages() {
        // Drive off the resolved Contact so the repository can merge system SMS by number.
        return Transformations.switchMap(contact, c -> {
            if (c == null) return new MutableLiveData<>(java.util.Collections.emptyList());
            return mRepository.getMessagesForContact(c);
        });
    }

    public void loadMessages(int contactId) {
        mContactId.setValue(contactId);
        mRepository.markAsRead(contactId);
    }

    public void sendMessage(@NonNull String body) {
        Contact c = contact.getValue();
        if (c == null || body.trim().isEmpty()) return;
        mSendResult.setValue(SendResult.SENDING);
        mRepository.sendMessage(c, body.trim(),
                () -> mSendResult.postValue(SendResult.SUCCESS));
    }

    public void retryMessage(int messageId) {
        mRepository.retryMessage(messageId);
    }

    public void deleteMessage(int messageId) {
        mRepository.deleteMessage(messageId);
    }

    public void deleteConversation() {
        Integer contactId = mContactId.getValue();
        if (contactId != null) {
            mRepository.deleteConversation(contactId);
        }
    }
}