package com.shadowvault.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.security.PinHasher;
import com.shadowvault.ui.BaseActivity;
import com.shadowvault.ui.dashboard.DashboardActivity;
import com.shadowvault.utils.VaultSession;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PinUnlockActivity extends BaseActivity {
    private PinDotView mPinDots;
    private NumPadView mNumPad;
    private MaterialButton mBiometricButton;
    private TextView mLockoutText;
    private ProgressBar mVerifyProgress;

    private final StringBuilder mCurrentPin = new StringBuilder();
    private int mWrongAttempts = 0;
    private final ExecutorService mVerifyExecutor = Executors.newSingleThreadExecutor();
    private CountDownTimer mLockoutTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_unlock);

        mPinDots = findViewById(R.id.pin_dots);
        mNumPad = findViewById(R.id.num_pad);
        mBiometricButton = findViewById(R.id.biometric_button);
        mLockoutText = findViewById(R.id.lockout_text);
        mVerifyProgress = findViewById(R.id.verify_progress);

        mNumPad.setOnKeyListener(new NumPadView.OnKeyListener() {
            @Override
            public void onDigit(int digit) { onPinDigit(digit); }
            @Override
            public void onBackspace() { onPinBackspace(); }
        });

        mBiometricButton.setOnClickListener(v -> showBiometricPrompt());

        setupBiometricVisibility();
    }

    private void setupBiometricVisibility() {
        BiometricManager biometricManager = BiometricManager.from(this);
        boolean available = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS;
        mBiometricButton.setVisibility(available ? View.VISIBLE : View.GONE);
    }

    private void showBiometricPrompt() {
        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setNegativeButtonText(getString(R.string.use_pin))
                .build();

        BiometricPrompt prompt = new BiometricPrompt(this, mVerifyExecutor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        runOnUiThread(PinUnlockActivity.this::onUnlockSuccess);
                    }

                    @Override
                    public void onAuthenticationFailed() { /* keep prompt open */ }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        // user tapped "Use PIN" or dismissed — PIN pad already visible
                    }
                });
        prompt.authenticate(promptInfo);
    }

    private void onPinDigit(int digit) {
        if (mCurrentPin.length() >= Constants.PIN_LENGTH) return;
        mCurrentPin.append(digit);
        mPinDots.push();
        if (mPinDots.isFull()) verifyPin(mCurrentPin.toString());
    }

    private void onPinBackspace() {
        if (mCurrentPin.length() > 0) {
            mCurrentPin.deleteCharAt(mCurrentPin.length() - 1);
            mPinDots.pop();
        }
    }

    private void verifyPin(@NonNull String enteredPin) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { redirectToLogin(); return; }

        mNumPad.setEnabled(false);
        mVerifyProgress.setVisibility(View.VISIBLE);

        FirebaseFirestore.getInstance()
                .collection(Constants.FIRESTORE_USERS)
                .document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    String hash = doc.getString(Constants.FIRESTORE_FIELD_PIN_HASH);
                    if (hash == null) { onVerificationFailed(); return; }
                    mVerifyExecutor.execute(() -> {
                        boolean ok = PinHasher.verify(enteredPin, hash);
                        runOnUiThread(ok ? this::onUnlockSuccess : this::onVerificationFailed);
                    });
                })
                .addOnFailureListener(e -> onVerificationFailed());
    }

    private void onUnlockSuccess() {
        VaultSession.getInstance().unlock();
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }

    private void onVerificationFailed() {
        mVerifyProgress.setVisibility(View.GONE);
        mCurrentPin.setLength(0);
        mPinDots.shake();
        mPinDots.clear();
        mWrongAttempts++;

        if (mWrongAttempts >= Constants.MAX_PIN_ATTEMPTS) {
            startLockout();
        } else {
            mNumPad.setEnabled(true);
        }
    }

    private void startLockout() {
        mNumPad.setEnabled(false);
        mLockoutText.setVisibility(View.VISIBLE);

        mLockoutTimer = new CountDownTimer(Constants.PIN_LOCKOUT_MS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                mLockoutText.setText(getString(
                        R.string.lockout_countdown, millisUntilFinished / 1000));
            }
            @Override
            public void onFinish() {
                mWrongAttempts = 0;
                mLockoutText.setVisibility(View.GONE);
                mNumPad.setEnabled(true);
            }
        }.start();
    }

    private void redirectToLogin() {
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mLockoutTimer != null) mLockoutTimer.cancel();
        mVerifyExecutor.shutdown();
    }
}
