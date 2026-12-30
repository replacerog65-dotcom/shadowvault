package com.shadowvault.ui.inbox;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.transition.MaterialSharedAxis;
import com.shadowvault.R;
import com.shadowvault.models.Message;
import com.shadowvault.ui.AvatarView;
import com.shadowvault.utils.DateUtils;
import com.shadowvault.viewmodel.MessageThreadViewModel;
import java.util.ArrayList;
import java.util.List;

public class MessageThreadFragment extends Fragment {

    private MessageThreadViewModel mVm;
    private MessageBubbleAdapter mAdapter;
    private RecyclerView mRecycler;
    private EditText mMessageInput;
    private MaterialButton mBtnSend;
    private String mContactPhone = "";

    private final ActivityResultLauncher<String> mSendSmsPermission =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) dispatchSend();
                        else Snackbar.make(requireView(),
                                R.string.permission_send_sms_rationale,
                                Snackbar.LENGTH_LONG).show();
                    });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MaterialSharedAxis enter = new MaterialSharedAxis(MaterialSharedAxis.Z, true);
        enter.setDuration(300);
        setEnterTransition(enter);
        MaterialSharedAxis ret = new MaterialSharedAxis(MaterialSharedAxis.Z, false);
        ret.setDuration(300);
        setReturnTransition(ret);
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_message_thread, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mVm = new ViewModelProvider(this).get(MessageThreadViewModel.class);

        int contactId = requireArguments().getInt("contactId");

        // ── Toolbar ─────────────────────────────────────────────────────────
        MaterialToolbar toolbar = view.findViewById(R.id.toolbar);
        AvatarView toolbarAvatar = view.findViewById(R.id.toolbar_avatar);
        TextView toolbarName  = view.findViewById(R.id.toolbar_name);
        TextView toolbarPhone = view.findViewById(R.id.toolbar_phone);

        toolbar.setNavigationOnClickListener(
                v -> requireActivity().getSupportFragmentManager().popBackStack());

        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_dial) {
                if (!mContactPhone.isEmpty()) {
                    startActivity(new Intent(Intent.ACTION_DIAL,
                            Uri.parse("tel:" + Uri.encode(mContactPhone))));
                }
                return true;
            } else if (id == R.id.action_delete_conversation) {
                confirmDeleteConversation();
                return true;
            }
            return false;
        });

        // ── RecyclerView ────────────────────────────────────────────────────
        mAdapter = new MessageBubbleAdapter(
                msgId -> mVm.deleteMessage(msgId),
                msgId -> mVm.retryMessage(msgId));

        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        mRecycler = view.findViewById(R.id.recycler_messages);
        mRecycler.setLayoutManager(lm);
        mRecycler.setAdapter(mAdapter);

        // Scroll to bottom when keyboard pushes layout up (adjustResize)
        mRecycler.addOnLayoutChangeListener(
                (v, l, t, r, b, ol, ot, or, ob) -> {
                    if (b < ob) scrollToBottom();
                });

        // ── Compose bar ─────────────────────────────────────────────────────
        mMessageInput = view.findViewById(R.id.message_input);
        mBtnSend = view.findViewById(R.id.btn_send);

        mMessageInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                mBtnSend.setEnabled(s.length() > 0);
            }
        });

        mBtnSend.setOnClickListener(v -> onSendClicked());

        // ── Observations ────────────────────────────────────────────────────
        mVm.contact.observe(getViewLifecycleOwner(), contact -> {
            if (contact != null) {
                String name = contact.displayName != null && !contact.displayName.isEmpty()
                        ? contact.displayName : contact.phoneNumber;
                mContactPhone = contact.phoneNumber;
                toolbarAvatar.setName(name);
                toolbarName.setText(name);
                toolbarPhone.setText(contact.phoneNumber);
            }
        });

        mVm.messages.observe(getViewLifecycleOwner(), messages -> {
            List<MessageBubbleAdapter.ThreadItem> items = buildThreadItems(messages);
            mAdapter.submitList(items, this::scrollToBottom);
        });

        mVm.sendResult.observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            mBtnSend.setEnabled(result != MessageThreadViewModel.SendResult.SENDING);
        });

        mVm.sendFailure.observe(getViewLifecycleOwner(), ignored ->
                Snackbar.make(view, R.string.error_send_failed, Snackbar.LENGTH_LONG).show());

        mVm.loadMessages(contactId);
    }

    // ── Send flow ─────────────────────────────────────────────────────────────

    private void onSendClicked() {
        String text = mMessageInput.getText() != null
                ? mMessageInput.getText().toString().trim() : "";
        if (text.isEmpty()) return;

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED) {
            dispatchSend();
        } else {
            mSendSmsPermission.launch(Manifest.permission.SEND_SMS);
        }
    }

    private void dispatchSend() {
        if (mMessageInput.getText() == null) return;
        String text = mMessageInput.getText().toString().trim();
        if (text.isEmpty()) return;
        mVm.sendMessage(text);
        mMessageInput.setText("");
        hideKeyboard();
    }

    // ── Delete conversation ───────────────────────────────────────────────────

    private void confirmDeleteConversation() {
        new AlertDialog.Builder(requireContext())
                .setMessage(R.string.action_delete_conversation)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    mVm.deleteConversation();
                    requireActivity().getSupportFragmentManager().popBackStack();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void scrollToBottom() {
        int last = mAdapter.getItemCount() - 1;
        if (last >= 0) mRecycler.scrollToPosition(last);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(mMessageInput.getWindowToken(), 0);
    }

    @NonNull
    private List<MessageBubbleAdapter.ThreadItem> buildThreadItems(
            @Nullable List<Message> messages) {
        List<MessageBubbleAdapter.ThreadItem> items = new ArrayList<>();
        if (messages == null) return items;
        String prevDate = null;
        for (Message msg : messages) {
            String date = DateUtils.formatDateSeparator(msg.timestamp);
            if (!date.equals(prevDate)) {
                items.add(new MessageBubbleAdapter.Separator(date));
                prevDate = date;
            }
            items.add(new MessageBubbleAdapter.MessageItem(msg));
        }
        return items;
    }
}