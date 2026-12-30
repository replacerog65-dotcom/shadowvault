package com.shadowvault.ui.inbox;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.android.material.transition.MaterialSharedAxis;
import com.shadowvault.R;
import com.shadowvault.models.ConversationSummary;
import com.shadowvault.viewmodel.InboxViewModel;

public class InboxFragment extends Fragment {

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
        return inflater.inflate(R.layout.fragment_inbox, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        InboxViewModel vm = new ViewModelProvider(this).get(InboxViewModel.class);

        ConversationAdapter adapter = new ConversationAdapter(conv -> openThread(view, conv));
        RecyclerView recycler = view.findViewById(R.id.recycler_conversations);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        attachSwipeToDelete(recycler, adapter, vm);

        View emptyState = view.findViewById(R.id.empty_state);
        view.findViewById(R.id.btn_go_to_contacts).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.nav_contacts));

        vm.conversations.observe(getViewLifecycleOwner(), conversations -> {
            adapter.submitList(conversations);
            boolean empty = conversations == null || conversations.isEmpty();
            emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    private void openThread(@NonNull View root, @NonNull ConversationSummary conv) {
        // Switch to SharedAxis for push navigation
        MaterialSharedAxis exit = new MaterialSharedAxis(MaterialSharedAxis.Z, true);
        exit.setDuration(300);
        setExitTransition(exit);
        MaterialSharedAxis reenter = new MaterialSharedAxis(MaterialSharedAxis.Z, false);
        reenter.setDuration(300);
        setReenterTransition(reenter);

        Bundle args = new Bundle();
        args.putInt("contactId", conv.contactId);
        Navigation.findNavController(root).navigate(R.id.nav_message_thread, args);
    }

    private void attachSwipeToDelete(@NonNull RecyclerView recycler,
                                     @NonNull ConversationAdapter adapter,
                                     @NonNull InboxViewModel vm) {
        int errorColor = ContextCompat.getColor(requireContext(), R.color.error);
        int onErrorColor = android.graphics.Color.WHITE;

        Paint bgPaint = new Paint();
        bgPaint.setColor(errorColor);

        Drawable deleteIcon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_delete);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv,
                                  @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                ConversationSummary item = adapter.getItem(vh.getAdapterPosition());
                vm.deleteConversation(item.contactId);
            }

            @Override
            public void onChildDraw(@NonNull Canvas c,
                                    @NonNull RecyclerView rv,
                                    @NonNull RecyclerView.ViewHolder vh,
                                    float dX, float dY, int actionState,
                                    boolean isCurrentlyActive) {
                View v = vh.itemView;
                if (dX < 0) {
                    c.drawRect(v.getRight() + dX, v.getTop(), v.getRight(), v.getBottom(), bgPaint);
                    if (deleteIcon != null) {
                        int iconSize = v.getHeight() / 3;
                        int iconTop  = v.getTop()  + (v.getHeight() - iconSize) / 2;
                        int iconLeft = v.getRight() - iconSize - 24;
                        deleteIcon.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize);
                        deleteIcon.setTintList(ColorStateList.valueOf(onErrorColor));
                        deleteIcon.draw(c);
                    }
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
            }
        }).attachToRecyclerView(recycler);
    }
}
