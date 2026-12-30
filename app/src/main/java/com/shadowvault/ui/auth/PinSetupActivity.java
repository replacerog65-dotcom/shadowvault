package com.shadowvault.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.security.PinHasher;
import com.shadowvault.ui.BaseActivity;
import com.shadowvault.ui.dashboard.DashboardActivity;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PinSetupActivity extends BaseActivity {
    private TextView mHeading;
    private PinDotView mPinDots;
    private NumPadView mNumPad;

    private final StringBuilder mCurrentPin = new StringBuilder();
    private String mFirstPin = null;
    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_setup);

        mHeading = findViewById(R.id.pin_heading);
        mPinDots = findViewById(R.id.pin_dots);
        mNumPad = findViewById(R.id.num_pad);

        mNumPad.setOnKeyListener(new NumPadView.OnKeyListener() {
            @Override
            public void onDigit(int digit) { onPinDigit(digit); }
            @Override
            public void onBackspace() { onPinBackspace(); }
        });
    }

    private void onPinDigit(int digit) {
        if (mCurrentPin.length() >= Constants.PIN_LENGTH) return;
        mCurrentPin.append(digit);
        mPinDots.push();
        if (mPinDots.isFull()) onPinComplete(mCurrentPin.toString());
    }

    private void onPinBackspace() {
        if (mCurrentPin.length() > 0) {
            mCurrentPin.deleteCharAt(mCurrentPin.length() - 1);
            mPinDots.pop();
        }
    }

    private void onPinComplete(@NonNull String pin) {
        if (mFirstPin == null) {
            mFirstPin = pin;
            mCurrentPin.setLength(0);
            mPinDots.clear();
            mHeading.setText(R.string.pin_confirm);
        } else if (mFirstPin.equals(pin)) {
            storePinAndProceed(pin);
        } else {
            mFirstPin = null;
            mCurrentPin.setLength(0);
            mPinDots.shake();
            mPinDots.clear();
            mHeading.setText(R.string.pin_setup);
        }
    }

    private void storePinAndProceed(@NonNull String pin) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { finish(); return; }

        mNumPad.setEnabled(false);

        mExecutor.execute(() -> {
            String hash = PinHasher.hash(pin);
            Map<String, Object> data = new HashMap<>();
            data.put(Constants.FIRESTORE_FIELD_PIN_HASH, hash);

            FirebaseFirestore.getInstance()
                    .collection(Constants.FIRESTORE_USERS)
                    .document(user.getUid())
                    .set(data, SetOptions.merge())
                    .addOnSuccessListener(unused -> {
                        startActivity(new Intent(this, DashboardActivity.class));
                        finish();
                    })
                    .addOnFailureListener(e -> runOnUiThread(() -> mNumPad.setEnabled(true)));
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mExecutor.shutdown();
    }
}
