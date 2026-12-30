package com.shadowvault.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.shadowvault.models.Contact;
import com.shadowvault.repository.ContactRepository;
import java.util.List;

public class ContactViewModel extends AndroidViewModel {

    public enum UiState { LOADING, SUCCESS, ERROR, EMPTY }

    private final ContactRepository mRepository;
    private final LiveData<List<Contact>> mContacts;
    private final MediatorLiveData<UiState> mUiState = new MediatorLiveData<>();

    public ContactViewModel(@NonNull Application application) {
        super(application);
        mRepository = new ContactRepository(application);
        mContacts = mRepository.getAllContacts();
        initUiState();
    }

    ContactViewModel(@NonNull Application application, @NonNull ContactRepository repository) {
        super(application);
        mRepository = repository;
        mContacts = mRepository.getAllContacts();
        initUiState();
    }

    private void initUiState() {
        mUiState.setValue(UiState.LOADING);
        mUiState.addSource(mContacts, contacts -> {
            if (contacts == null) {
                mUiState.setValue(UiState.LOADING);
            } else if (contacts.isEmpty()) {
                mUiState.setValue(UiState.EMPTY);
            } else {
                mUiState.setValue(UiState.SUCCESS);
            }
        });
    }

    @NonNull
    public LiveData<List<Contact>> getContacts() {
        return mContacts;
    }

    @NonNull
    public LiveData<UiState> getUiState() {
        return mUiState;
    }

    public void addContact(@NonNull String name, @NonNull String phoneNumber) {
        Contact contact = new Contact();
        contact.displayName = name.isEmpty() ? null : name;
        contact.phoneNumber = phoneNumber;
        contact.createdAt = System.currentTimeMillis();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) contact.userId = user.getUid();
        mRepository.addContact(contact);
    }

    public void removeContact(@NonNull Contact contact) {
        mRepository.removeContact(contact);
    }
}