package com.shadowvault.ui.calllog;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.transition.MaterialSharedAxis;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.models.CallLog;
import com.shadowvault.ui.AvatarView;
import com.shadowvault.viewmodel.ContactCallHistoryViewModel;

public class ContactCallHistoryFragment extends Fragment {

    private ContactCallHistoryViewModel mVm;
    private String mContactPhone = "";
    @Nullable private String mActiveFilter = null;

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
        return inflater.inflate(R.layout.fragment_contact_call_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mVm = new ViewModelProvider(this).get(ContactCallHistoryViewModel.class);
        int contactId = requireArguments().getInt("contactId");

        // ── Toolbar ─────────────────────────────────────────────────────────
        MaterialToolbar toolbar = view.findViewById(R.id.toolbar);
        AvatarView avatar = view.findViewById(R.id.toolbar_avatar);
        TextView name = view.findViewById(R.id.toolbar_name);

        toolbar.setNavigationOnClickListener(
                v -> requireActivity().getSupportFragmentManager().popBackStack());
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_dial) {
                dial();
                return true;
            } else if (id == R.id.action_delete_conversation) {
                confirmDeleteAll();
                return true;
            }
            return false;
        });

        // ── RecyclerView ────────────────────────────────────────────────────
        CallLogAdapter adapter = new CallLogAdapter(new CallLogAdapter.OnItemClickListener() {
            @Override public void onDial(@NonNull CallLog callLog) {
                startActivity(new Intent(Intent.ACTION_DIAL,
                        Uri.parse("tel:" + Uri.encode(callLog.number))));
            }
            @Override public void onLongPress(@NonNull CallLog callLog) {
                new AlertDialog.Builder(requireContext())
                        .setMessage(R.string.call_log_delete_confirm)
                        .setPositiveButton(R.string.action_delete,
                                (d, w) -> mVm.deleteCallLog(callLog.id))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });

        RecyclerView recycler = view.findViewById(R.id.recycler_calls);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        View emptyState = view.findViewById(R.id.empty_state);
        TextView emptyLabel = view.findViewById(R.id.empty_label);

        // ── Stats card ──────────────────────────────────────────────────────
        TextView statTotal    = view.findViewById(R.id.stat_total);
        TextView statIncoming = view.findViewById(R.id.stat_incoming);
        TextView statOutgoing = view.findViewById(R.id.stat_outgoing);
        TextView statMissed   = view.findViewById(R.id.stat_missed);

        // ── Filter chips ────────────────────────────────────────────────────
        ChipGroup chipGroup = view.findViewById(R.id.chip_group_filter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_incoming)      mActiveFilter = Constants.CALL_TYPE_INCOMING;
            else if (id == R.id.chip_outgoing) mActiveFilter = Constants.CALL_TYPE_OUTGOING;
            else if (id == R.id.chip_missed)   mActiveFilter = Constants.CALL_TYPE_MISSED;
            else                               mActiveFilter = null;
            mVm.setFilter(mActiveFilter);
        });

        // ── Observers ───────────────────────────────────────────────────────
        mVm.contact.observe(getViewLifecycleOwner(), contact -> {
            if (contact == null) return;
            String label = contact.displayName != null && !contact.displayName.isEmpty()
                    ? contact.displayName : contact.phoneNumber;
            mContactPhone = contact.phoneNumber;
            avatar.setName(label);
            name.setText(label);
        });

        mVm.calls.observe(getViewLifecycleOwner(), calls -> {
            adapter.submitList(calls);
            boolean empty = calls == null || calls.isEmpty();
            emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
            if (empty) emptyLabel.setText(emptyLabelForFilter());
        });

        mVm.summary.observe(getViewLifecycleOwner(), s -> {
            if (s == null) return;
            statTotal.setText(String.valueOf(s.totalCallCount));
            statIncoming.setText(String.valueOf(s.incomingCallCount));
            statOutgoing.setText(String.valueOf(s.outgoingCallCount));
            statMissed.setText(String.valueOf(s.missedCallCount));
        });

        mVm.loadContact(contactId);
    }

    private void dial() {
        if (!mContactPhone.isEmpty()) {
            startActivity(new Intent(Intent.ACTION_DIAL,
                    Uri.parse("tel:" + Uri.encode(mContactPhone))));
        }
    }

    private void confirmDeleteAll() {
        new AlertDialog.Builder(requireContext())
                .setMessage(R.string.call_history_delete_all_confirm)
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    mVm.deleteAll();
                    requireActivity().getSupportFragmentManager().popBackStack();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private int emptyLabelForFilter() {
        if (Constants.CALL_TYPE_INCOMING.equals(mActiveFilter)) return R.string.call_empty_incoming;
        if (Constants.CALL_TYPE_OUTGOING.equals(mActiveFilter)) return R.string.call_empty_outgoing;
        if (Constants.CALL_TYPE_MISSED.equals(mActiveFilter))   return R.string.call_empty_missed;
        return R.string.call_empty_all;
    }
}