package com.shadowvault.ui.calllog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.transition.MaterialFadeThrough;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.ChipGroup;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.models.CallSummary;
import com.shadowvault.viewmodel.CallLogViewModel;

public class CallLogsFragment extends Fragment {

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setEnterTransition(new MaterialFadeThrough());
        setExitTransition(new MaterialFadeThrough());
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_call_logs, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        CallLogViewModel vm = new ViewModelProvider(this).get(CallLogViewModel.class);

        CallSummaryAdapter adapter = new CallSummaryAdapter(new CallSummaryAdapter.OnClickListener() {
            @Override
            public void onClick(@NonNull CallSummary summary) {
                Bundle args = new Bundle();
                args.putInt("contactId", summary.contactId);
                NavHostFragment.findNavController(CallLogsFragment.this)
                        .navigate(R.id.nav_contact_call_history, args);
            }

            @Override
            public void onLongClick(@NonNull CallSummary summary) {
                showDeleteDialog(summary, vm);
            }
        });

        RecyclerView recycler = view.findViewById(R.id.recycler_call_logs);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        View emptyState = view.findViewById(R.id.empty_state);

        vm.callSummaries.observe(getViewLifecycleOwner(), summaries -> {
            adapter.submitList(summaries);
            boolean empty = summaries == null || summaries.isEmpty();
            emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });

        ChipGroup chipGroup = view.findViewById(R.id.chip_group_filter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_missed) {
                vm.setFilter(Constants.CALL_TYPE_MISSED);
            } else {
                vm.setFilter(null);
            }
        });
    }

    private void showDeleteDialog(@NonNull CallSummary summary, @NonNull CallLogViewModel vm) {
        new AlertDialog.Builder(requireContext())
                .setMessage(R.string.call_summary_delete_confirm)
                .setPositiveButton(R.string.action_delete,
                        (d, w) -> vm.deleteAllForContact(summary.contactId))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}