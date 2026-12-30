package com.shadowvault.ui.contacts;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.shadowvault.R;
import com.shadowvault.models.Contact;
import com.shadowvault.ui.AvatarView;
import java.util.List;

public class ContactAdapter extends ListAdapter<Contact, ContactAdapter.ViewHolder> {

    public interface OnDeleteListener {
        void onDelete(@NonNull Contact contact);
    }

    private final OnDeleteListener mDeleteListener;
    private boolean mAnimateEntrance = false;

    public ContactAdapter(@NonNull OnDeleteListener deleteListener) {
        super(DIFF_CALLBACK);
        mDeleteListener = deleteListener;
    }

    @Override
    public void onCurrentListChanged(@NonNull List<Contact> previousList,
                                     @NonNull List<Contact> currentList) {
        if (previousList.isEmpty() && !currentList.isEmpty()) {
            mAnimateEntrance = true;
        } else if (!previousList.isEmpty()) {
            mAnimateEntrance = false;
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Contact contact = getItem(position);
        String name = contact.displayName != null && !contact.displayName.isEmpty()
                ? contact.displayName : contact.phoneNumber;

        holder.name.setText(name);
        holder.phone.setText(contact.phoneNumber);
        holder.avatar.setName(name);
        holder.btnDelete.setOnClickListener(v -> mDeleteListener.onDelete(contact));

        if (mAnimateEntrance) {
            float dy = 24 * holder.itemView.getContext().getResources().getDisplayMetrics().density;
            holder.itemView.setAlpha(0f);
            holder.itemView.setTranslationY(dy);
            holder.itemView.animate()
                    .alpha(1f).translationY(0f)
                    .setStartDelay(position * 40L)
                    .setDuration(220)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            holder.itemView.setAlpha(1f);
            holder.itemView.setTranslationY(0f);
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        AvatarView avatar;
        TextView name;
        TextView phone;
        View btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.avatar);
            name = itemView.findViewById(R.id.contact_name);
            phone = itemView.findViewById(R.id.contact_phone);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }

    private static final DiffUtil.ItemCallback<Contact> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Contact>() {
                @Override
                public boolean areItemsTheSame(@NonNull Contact a, @NonNull Contact b) {
                    return a.id == b.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull Contact a, @NonNull Contact b) {
                    return a.phoneNumber.equals(b.phoneNumber)
                            && java.util.Objects.equals(a.displayName, b.displayName);
                }
            };
}
