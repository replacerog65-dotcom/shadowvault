package com.shadowvault.ui.inbox;

import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.models.ConversationSummary;
import com.shadowvault.ui.AvatarView;
import com.shadowvault.utils.DateUtils;
import java.util.List;

public class ConversationAdapter
        extends ListAdapter<ConversationSummary, ConversationAdapter.ViewHolder> {

    public interface OnClickListener {
        void onClick(@NonNull ConversationSummary conversation);
    }

    private final OnClickListener mClickListener;
    private boolean mAnimateEntrance = false;

    public ConversationAdapter(@NonNull OnClickListener clickListener) {
        super(DIFF);
        mClickListener = clickListener;
    }

    @Override
    public void onCurrentListChanged(@NonNull List<ConversationSummary> previousList,
                                     @NonNull List<ConversationSummary> currentList) {
        if (previousList.isEmpty() && !currentList.isEmpty()) {
            mAnimateEntrance = true;
        } else if (!previousList.isEmpty()) {
            mAnimateEntrance = false;
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ConversationSummary s = getItem(position);
        String name = s.displayName != null && !s.displayName.isEmpty()
                ? s.displayName : s.phoneNumber;

        h.name.setText(name);
        h.preview.setText(buildPreview(s));
        h.timestamp.setText(s.lastTimestamp > 0
                ? DateUtils.formatConversationTimestamp(s.lastTimestamp) : "");

        if (s.unreadCount > 0) {
            h.badge.setVisibility(View.VISIBLE);
            h.badge.setText(s.unreadCount > 99 ? "99+" : String.valueOf(s.unreadCount));
        } else {
            h.badge.setVisibility(View.GONE);
        }

        h.avatar.setName(name);
        h.itemView.setOnClickListener(v -> mClickListener.onClick(s));

        if (mAnimateEntrance) {
            float dy = 24 * h.itemView.getContext().getResources().getDisplayMetrics().density;
            h.itemView.setAlpha(0f);
            h.itemView.setTranslationY(dy);
            h.itemView.animate()
                    .alpha(1f).translationY(0f)
                    .setStartDelay(position * 40L)
                    .setDuration(220)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            h.itemView.setAlpha(1f);
            h.itemView.setTranslationY(0f);
        }
    }

    @NonNull
    private static CharSequence buildPreview(@NonNull ConversationSummary s) {
        if (s.lastMessageBody == null || s.lastMessageBody.isEmpty()) {
            return ""; // no messages yet for this protected contact
        }
        String body = s.lastMessageBody.length() > 60
                ? s.lastMessageBody.substring(0, 60) + "…"
                : s.lastMessageBody;
        boolean isOutgoing = Constants.DIRECTION_OUTGOING.equals(s.lastDirection)
                || Constants.DIRECTION_OUTGOING_FAILED.equals(s.lastDirection);
        if (!isOutgoing) return body;
        String prefix = "You: ";
        SpannableString span = new SpannableString(prefix + body);
        span.setSpan(new StyleSpan(Typeface.ITALIC), 0, prefix.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return span;
    }

    public ConversationSummary getItem(int position) {
        return super.getItem(position);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        AvatarView avatar;
        TextView name, preview, timestamp, badge;

        ViewHolder(@NonNull View v) {
            super(v);
            avatar = v.findViewById(R.id.avatar);
            name = v.findViewById(R.id.contact_name);
            preview = v.findViewById(R.id.message_preview);
            timestamp = v.findViewById(R.id.timestamp);
            badge = v.findViewById(R.id.unread_badge);
        }
    }

    private static final DiffUtil.ItemCallback<ConversationSummary> DIFF =
            new DiffUtil.ItemCallback<ConversationSummary>() {
                @Override
                public boolean areItemsTheSame(@NonNull ConversationSummary a,
                                               @NonNull ConversationSummary b) {
                    return a.contactId == b.contactId;
                }

                @Override
                public boolean areContentsTheSame(@NonNull ConversationSummary a,
                                                  @NonNull ConversationSummary b) {
                    return a.lastTimestamp == b.lastTimestamp && a.unreadCount == b.unreadCount
                            && a.lastMessageBody.equals(b.lastMessageBody);
                }
            };
}
