package com.shadowvault.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AuthRepository {
    private final FirebaseAuth mAuth;

    public AuthRepository() {
        mAuth = FirebaseAuth.getInstance();
    }

    @NonNull
    public Task<AuthResult> register(@NonNull String email, @NonNull String password) {
        return mAuth.createUserWithEmailAndPassword(email, password);
    }

    @NonNull
    public Task<AuthResult> login(@NonNull String email, @NonNull String password) {
        return mAuth.signInWithEmailAndPassword(email, password);
    }

    public void logout() {
        mAuth.signOut();
    }

    @Nullable
    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }

    @NonNull
    public Task<AuthResult> signInWithCredential(@NonNull AuthCredential credential) {
        return mAuth.signInWithCredential(credential);
    }

    @NonNull
    public Task<Void> sendPasswordReset(@NonNull String email) {
        return mAuth.sendPasswordResetEmail(email);
    }
}
