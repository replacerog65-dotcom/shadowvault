package com.shadowvault.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import com.google.firebase.auth.AuthCredential;
import com.shadowvault.repository.AuthRepository;

public class AuthViewModel extends AndroidViewModel {
    private final AuthRepository mAuthRepository;
    public final MutableLiveData<AuthState> authState = new MutableLiveData<>(AuthState.UNAUTHENTICATED);
    public final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public AuthViewModel(@NonNull Application application) {
        super(application);
        mAuthRepository = new AuthRepository();
        if (mAuthRepository.getCurrentUser() != null) {
            authState.setValue(AuthState.AUTHENTICATED);
        }
    }

    public void register(@NonNull String email, @NonNull String password) {
        authState.setValue(AuthState.LOADING);
        mAuthRepository.register(email, password)
                .addOnSuccessListener(r -> authState.postValue(AuthState.AUTHENTICATED))
                .addOnFailureListener(e -> {
                    errorMessage.postValue(e.getMessage());
                    authState.postValue(AuthState.ERROR);
                });
    }

    public void login(@NonNull String email, @NonNull String password) {
        authState.setValue(AuthState.LOADING);
        mAuthRepository.login(email, password)
                .addOnSuccessListener(r -> authState.postValue(AuthState.AUTHENTICATED))
                .addOnFailureListener(e -> {
                    errorMessage.postValue(e.getMessage());
                    authState.postValue(AuthState.ERROR);
                });
    }

    public void signInWithGoogleCredential(@NonNull AuthCredential credential) {
        authState.setValue(AuthState.LOADING);
        mAuthRepository.signInWithCredential(credential)
                .addOnSuccessListener(result -> {
                    boolean isNew = result.getAdditionalUserInfo() != null
                            && result.getAdditionalUserInfo().isNewUser();
                    authState.postValue(isNew ? AuthState.AUTHENTICATED_NEW_USER : AuthState.AUTHENTICATED);
                })
                .addOnFailureListener(e -> {
                    errorMessage.postValue(e.getMessage());
                    authState.postValue(AuthState.ERROR);
                });
    }

    public void logout() {
        mAuthRepository.logout();
        authState.setValue(AuthState.UNAUTHENTICATED);
    }

    public void sendPasswordReset(@NonNull String email) {
        mAuthRepository.sendPasswordReset(email);
    }
}
