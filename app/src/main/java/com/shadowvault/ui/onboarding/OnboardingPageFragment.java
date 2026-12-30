package com.shadowvault.ui.onboarding;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.shadowvault.R;
import java.util.ArrayList;
import java.util.List;

public class OnboardingPageFragment extends Fragment {

    private static final String ARG_PAGE = "page";

    private final ActivityResultLauncher<String[]> mSmsPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> requestDefaultSmsApp());

    private final ActivityResultLauncher<android.content.Intent> mDefaultSmsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {});

    private final ActivityResultLauncher<String[]> mCallPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {});

    @NonNull
    public static OnboardingPageFragment newInstance(int page) {
        OnboardingPageFragment fragment = new OnboardingPageFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_PAGE, page);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_onboarding_page, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        int page = requireArguments().getInt(ARG_PAGE);
        ImageView illustration = view.findViewById(R.id.illustration);
        TextView title = view.findViewById(R.id.onboarding_title);
        TextView body = view.findViewById(R.id.onboarding_body);
        MaterialButton button = view.findViewById(R.id.action_button);

        switch (page) {
            case 0:
                illustration.setImageResource(R.drawable.ic_chat_shield);
                title.setText(R.string.onboarding_sms_title);
                body.setText(R.string.onboarding_sms_body);
                button.setText(R.string.onboarding_sms_button);
                button.setOnClickListener(v -> requestSmsPermissions());
                break;
            case 1:
                illustration.setImageResource(R.drawable.ic_phone_shield);
                title.setText(R.string.onboarding_calls_title);
                body.setText(R.string.onboarding_calls_body);
                button.setText(R.string.onboarding_calls_button);
                button.setOnClickListener(v -> requestCallPermissions());
                break;
            case 2:
                illustration.setImageResource(R.drawable.ic_battery_shield);
                title.setText(R.string.onboarding_battery_title);
                body.setText(R.string.onboarding_battery_body);
                button.setText(R.string.onboarding_battery_button);
                button.setOnClickListener(v -> openBatterySettings());
                break;
        }
    }

    private void requestSmsPermissions() {
        List<String> perms = new ArrayList<>();
        perms.add(android.Manifest.permission.RECEIVE_SMS);
        perms.add(android.Manifest.permission.READ_SMS);
        perms.add(android.Manifest.permission.SEND_SMS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(android.Manifest.permission.POST_NOTIFICATIONS);
        }
        mSmsPermLauncher.launch(perms.toArray(new String[0]));
    }

    /** Prompt the user to make ShadowVault the default SMS app (true SMS interception). */
    private void requestDefaultSmsApp() {
        android.content.Intent intent =
                com.shadowvault.utils.SmsAppUtils.buildDefaultSmsRequestIntent(requireContext());
        if (intent != null) {
            mDefaultSmsLauncher.launch(intent);
        }
    }

    private void requestCallPermissions() {
        mCallPermLauncher.launch(new String[]{
            android.Manifest.permission.READ_CALL_LOG,
            android.Manifest.permission.WRITE_CALL_LOG,
            android.Manifest.permission.READ_PHONE_STATE
        });
    }

    private void openBatterySettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + requireContext().getPackageName()));
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }
}