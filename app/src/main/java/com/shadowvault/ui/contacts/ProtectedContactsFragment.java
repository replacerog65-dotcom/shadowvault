package com.shadowvault.ui.contacts;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.transition.MaterialFadeThrough;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.shadowvault.R;
import com.shadowvault.viewmodel.ContactViewModel;

public class ProtectedContactsFragment extends Fragment {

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
        return inflater.inflate(R.layout.fragment_protected_contacts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ContactViewModel vm = new ViewModelProvider(requireActivity()).get(ContactViewModel.class);

        ContactAdapter adapter = new ContactAdapter(contact -> vm.removeContact(contact));
        RecyclerView recycler = view.findViewById(R.id.recycler_contacts);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        View emptyState = view.findViewById(R.id.empty_state);
        view.findViewById(R.id.btn_add_contact_empty).setOnClickListener(v -> showAddSheet());

        FloatingActionButton fab = view.findViewById(R.id.fab_add_contact);
        fab.setOnClickListener(v -> showAddSheet());

        vm.getContacts().observe(getViewLifecycleOwner(), contacts -> {
            adapter.submitList(contacts);
        });

        vm.getUiState().observe(getViewLifecycleOwner(), state -> {
            boolean isEmpty = state == ContactViewModel.UiState.EMPTY
                    || state == ContactViewModel.UiState.LOADING;
            emptyState.setVisibility(
                    state == ContactViewModel.UiState.EMPTY ? View.VISIBLE : View.GONE);
            recycler.setVisibility(
                    state == ContactViewModel.UiState.SUCCESS ? View.VISIBLE : View.GONE);
        });
    }

    private void showAddSheet() {
        new AddContactBottomSheet().show(getChildFragmentManager(), "add_contact");
    }
}
