package com.shadowvault.ui.contacts;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.shadowvault.R;
import com.shadowvault.utils.PhoneNumberUtils;
import com.shadowvault.viewmodel.ContactViewModel;

public class AddContactBottomSheet extends BottomSheetDialogFragment {

    private TextInputLayout mNameLayout;
    private TextInputEditText mNameInput;
    private TextInputLayout mPhoneLayout;
    private TextInputEditText mPhoneInput;
    private ContactViewModel mViewModel;

    private final ActivityResultLauncher<String> mContactPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) pickContact();
            });

    private final ActivityResultLauncher<Intent> mContactPicker =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    handlePickResult(result.getData());
                }
            });

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.layout_bottom_sheet_add_contact, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mViewModel = new ViewModelProvider(requireActivity()).get(ContactViewModel.class);

        mNameLayout = view.findViewById(R.id.layout_display_name);
        mNameInput = view.findViewById(R.id.input_display_name);
        mPhoneLayout = view.findViewById(R.id.layout_phone_number);
        mPhoneInput = view.findViewById(R.id.input_phone_number);

        Chip chipPick = view.findViewById(R.id.chip_pick_contact);
        chipPick.setOnClickListener(v -> checkContactsPermission());

        view.findViewById(R.id.btn_add).setOnClickListener(v -> attemptAdd());
        view.findViewById(R.id.btn_cancel).setOnClickListener(v -> dismiss());
    }

    private void checkContactsPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(),
                android.Manifest.permission.READ_CONTACTS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pickContact();
        } else {
            mContactPermLauncher.launch(android.Manifest.permission.READ_CONTACTS);
        }
    }

    private void pickContact() {
        mContactPicker.launch(new Intent(Intent.ACTION_PICK,
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI));
    }

    private void handlePickResult(@NonNull Intent data) {
        Uri uri = data.getData();
        if (uri == null) return;
        String[] projection = {
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        };
        try (Cursor cursor = requireContext().getContentResolver()
                .query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                mNameInput.setText(cursor.getString(0));
                mPhoneInput.setText(cursor.getString(1));
            }
        }
    }

    private void attemptAdd() {
        mNameLayout.setError(null);
        mPhoneLayout.setError(null);

        String name = mNameInput.getText() != null
                ? mNameInput.getText().toString().trim() : "";
        String phone = mPhoneInput.getText() != null
                ? mPhoneInput.getText().toString().trim() : "";

        if (phone.isEmpty()) {
            mPhoneLayout.setError(getString(R.string.error_phone_required));
            return;
        }

        String normalized = PhoneNumberUtils.normalize(phone, "TZ");
        if (!normalized.startsWith("+")) {
            mPhoneLayout.setError(getString(R.string.error_invalid_phone));
            return;
        }

        mViewModel.addContact(name, normalized);
        android.widget.Toast.makeText(requireContext(),
                R.string.contact_added, android.widget.Toast.LENGTH_SHORT).show();
        dismiss();
    }
}