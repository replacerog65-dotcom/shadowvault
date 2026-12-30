package com.shadowvault.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import androidx.core.content.ContextCompat;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.GoogleAuthProvider;
import com.shadowvault.R;
import com.shadowvault.ui.BaseActivity;
import com.shadowvault.viewmodel.AuthState;
import com.shadowvault.viewmodel.AuthViewModel;

public class LoginActivity extends BaseActivity {
    private AuthViewModel mViewModel;
    private TextInputLayout mEmailLayout;
    private TextInputLayout mPasswordLayout;
    private TextInputEditText mEmailInput;
    private TextInputEditText mPasswordInput;
    private MaterialButton mSignInButton;
    private MaterialButton mGoogleSignInButton;
    private ProgressBar mProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mEmailLayout = findViewById(R.id.email_layout);
        mPasswordLayout = findViewById(R.id.password_layout);
        mEmailInput = findViewById(R.id.email_input);
        mPasswordInput = findViewById(R.id.password_input);
        mSignInButton = findViewById(R.id.sign_in_button);
        mGoogleSignInButton = findViewById(R.id.google_sign_in_button);
        mProgress = findViewById(R.id.progress);

        mViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        mViewModel.authState.observe(this, this::onAuthStateChanged);
        mViewModel.errorMessage.observe(this, this::showError);

        mSignInButton.setOnClickListener(v -> attemptLogin());
        mGoogleSignInButton.setOnClickListener(v -> launchGoogleSignIn());
        findViewById(R.id.forgot_password_button).setOnClickListener(v -> onForgotPassword());
        findViewById(R.id.register_link).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String email = text(mEmailInput);
        String password = text(mPasswordInput);

        mEmailLayout.setError(null);
        mPasswordLayout.setError(null);

        if (email.isEmpty()) { mEmailLayout.setError(getString(R.string.error_email_required)); return; }
        if (password.isEmpty()) { mPasswordLayout.setError(getString(R.string.error_password_required)); return; }

        mViewModel.login(email, password);
    }

    private void launchGoogleSignIn() {
        setInputsEnabled(false);
        mProgress.setVisibility(View.VISIBLE);

        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(getString(R.string.google_web_client_id))
                .setAutoSelectEnabled(false)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build();

        CredentialManager credentialManager = CredentialManager.create(this);
        credentialManager.getCredentialAsync(
                this,
                request,
                null,
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        handleGoogleCredential(result);
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        mProgress.setVisibility(View.GONE);
                        setInputsEnabled(true);
                        if (e instanceof GetCredentialCancellationException) {
                            return;
                        }
                        String msg = (e instanceof NoCredentialException)
                                ? getString(R.string.error_no_google_account)
                                : getString(R.string.error_google_sign_in_failed);
                        Snackbar.make(mSignInButton, msg, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    private void handleGoogleCredential(GetCredentialResponse response) {
        androidx.credentials.Credential credential = response.getCredential();
        if (GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            GoogleIdTokenCredential googleCred = GoogleIdTokenCredential.createFrom(credential.getData());
            mViewModel.signInWithGoogleCredential(
                    GoogleAuthProvider.getCredential(googleCred.getIdToken(), null));
        } else {
            mProgress.setVisibility(View.GONE);
            setInputsEnabled(true);
            Snackbar.make(mSignInButton, R.string.error_google_sign_in_failed, Snackbar.LENGTH_LONG).show();
        }
    }

    private void onAuthStateChanged(AuthState state) {
        boolean loading = state == AuthState.LOADING;
        mProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        mSignInButton.setEnabled(!loading);
        mGoogleSignInButton.setEnabled(!loading);
        setInputsEnabled(!loading);

        if (state == AuthState.AUTHENTICATED) {
            startActivity(new Intent(this, PinUnlockActivity.class));
            finish();
        } else if (state == AuthState.AUTHENTICATED_NEW_USER) {
            startActivity(new Intent(this, PinSetupActivity.class));
            finish();
        }
    }

    private void onForgotPassword() {
        String email = text(mEmailInput);
        if (email.isEmpty()) {
            mEmailLayout.setError(getString(R.string.error_email_required));
            return;
        }
        mViewModel.sendPasswordReset(email);
        Snackbar.make(mSignInButton, R.string.password_reset_sent, Snackbar.LENGTH_LONG).show();
    }

    private void showError(String message) {
        if (message != null) {
            Snackbar.make(mSignInButton, message, Snackbar.LENGTH_LONG).show();
        }
    }

    private void setInputsEnabled(boolean enabled) {
        mEmailInput.setEnabled(enabled);
        mPasswordInput.setEnabled(enabled);
    }

    private static String text(TextInputEditText input) {
        CharSequence s = input.getText();
        return s != null ? s.toString().trim() : "";
    }
}