package com.shadowvault.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.shadowvault.models.ConversationSummary;
import com.shadowvault.repository.MessageRepository;
import java.util.List;

public class InboxViewModel extends AndroidViewModel {
    private final MessageRepository mRepository;
    public final LiveData<List<ConversationSummary>> conversations;
    public final LiveData<Integer> totalUnreadCount;

    public InboxViewModel(@NonNull Application application) {
        super(application);
        mRepository = new MessageRepository(application);
        conversations = mRepository.getConversations();
        totalUnreadCount = mRepository.getTotalUnreadCount();
    }

    public void deleteConversation(int contactId) {
        mRepository.deleteConversation(contactId);
    }
}