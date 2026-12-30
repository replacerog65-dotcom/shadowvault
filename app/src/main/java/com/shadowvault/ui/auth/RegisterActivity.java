package com.shadowvault.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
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
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.ui.BaseActivity;
import com.shadowvault.viewmodel.AuthState;
import com.shadowvault.viewmodel.AuthViewModel;

public class RegisterActivity extends BaseActivity {
    private AuthViewModel mViewModel;
    private TextInputLayout mEmailLayout;
    private TextInputLayout mPasswordLayout;
    private TextInputLayout mConfirmPasswordLayout;
    private TextInputEditText mEmailInput;
    private TextInputEditText mPasswordInput;
    private TextInputEditText mConfirmPasswordInput;
    private MaterialButton mCreateButton;
    private MaterialButton mGoogleSignInButton;
    private ProgressBar mProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mEmailLayout = findViewById(R.id.email_layout);
        mPasswordLayout = findViewById(R.id.password_layout);
        mConfirmPasswordLayout = findViewById(R.id.confirm_password_layout);
        mEmailInput = findViewById(R.id.email_input);
        mPasswordInput = findViewById(R.id.password_input);
        mConfirmPasswordInput = findViewById(R.id.confirm_password_input);
        mCreateButton = findViewById(R.id.create_button);
        mGoogleSignInButton = findViewById(R.id.google_sign_in_button);
        mProgress = findViewById(R.id.progress);

        mViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        mViewModel.authState.observe(this, this::onAuthStateChanged);
        mViewModel.errorMessage.observe(this, this::showError);

        mCreateButton.setOnClickListener(v -> attemptRegister());
        mGoogleSignInButton.setOnClickListener(v -> launchGoogleSignIn());
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String email = text(mEmailInput);
        String password = text(mPasswordInput);
        String confirm = text(mConfirmPasswordInput);

        mEmailLayout.setError(null);
        mPasswordLayout.setError(null);
        mConfirmPasswordLayout.setError(null);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            mEmailLayout.setError(getString(R.string.error_invalid_email));
            return;
        }
        if (password.length() < Constants.MIN_PASSWORD_LENGTH) {
            mPasswordLayout.setError(getString(R.string.error_password_too_short));
            return;
        }
        if (!password.equals(confirm)) {
            mConfirmPasswordLayout.setError(getString(R.string.error_passwords_do_not_match));
            return;
        }

        mViewModel.register(email, password);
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
                        Snackbar.make(mCreateButton, msg, Snackbar.LENGTH_LONG).show();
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
            Snackbar.make(mCreateButton, R.string.error_google_sign_in_failed, Snackbar.LENGTH_LONG).show();
        }
    }

    private void onAuthStateChanged(AuthState state) {
        boolean loading = state == AuthState.LOADING;
        mProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        mCreateButton.setEnabled(!loading);
        mGoogleSignInButton.setEnabled(!loading);
        setInputsEnabled(!loading);

        if (state == AuthState.AUTHENTICATED || state == AuthState.AUTHENTICATED_NEW_USER) {
            startActivity(new Intent(this, PinSetupActivity.class));
            finish();
        }
    }

    private void showError(String message) {
        if (message != null) {
            Snackbar.make(mCreateButton, message, Snackbar.LENGTH_LONG).show();
        }
    }

    private void setInputsEnabled(boolean enabled) {
        mEmailInput.setEnabled(enabled);
        mPasswordInput.setEnabled(enabled);
        mConfirmPasswordInput.setEnabled(enabled);
    }

    private static String text(TextInputEditText input) {
        CharSequence s = input.getText();
        return s != null ? s.toString().trim() : "";
    }
}
