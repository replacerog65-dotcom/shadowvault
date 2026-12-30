package com.shadowvault.ui.calllog;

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
import com.shadowvault.models.CallSummary;
import com.shadowvault.ui.AvatarView;
import com.shadowvault.utils.DateUtils;
import java.util.List;

public class CallSummaryAdapter extends ListAdapter<CallSummary, CallSummaryAdapter.ViewHolder> {

    public interface OnClickListener {
        void onClick(@NonNull CallSummary summary);
        void onLongClick(@NonNull CallSummary summary);
    }

    private final OnClickListener mListener;
    private boolean mAnimateEntrance = false;

    public CallSummaryAdapter(@NonNull OnClickListener listener) {
        super(DIFF);
        mListener = listener;
    }

    @Override
    public void onCurrentListChanged(@NonNull List<CallSummary> prev,
                                     @NonNull List<CallSummary> curr) {
        mAnimateEntrance = prev.isEmpty() && !curr.isEmpty();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_call_summary, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        CallSummary s = getItem(position);
        String name = s.displayName != null && !s.displayName.isEmpty()
                ? s.displayName : s.phoneNumber;

        h.avatar.setName(name);
        h.contactName.setText(name);
        h.lastCallSummary.setText(buildSummaryLine(s));

        if (s.totalCallCount > 0) {
            h.totalCalls.setVisibility(View.VISIBLE);
            h.totalCalls.setText(h.itemView.getContext().getResources()
                    .getQuantityString(R.plurals.call_count, s.totalCallCount, s.totalCallCount));
        } else {
            h.totalCalls.setVisibility(View.GONE);
        }

        if (s.missedCallCount > 0) {
            h.missedCalls.setVisibility(View.VISIBLE);
            h.missedCalls.setText(h.itemView.getContext()
                    .getString(R.string.missed_call_count, s.missedCallCount));
        } else {
            h.missedCalls.setVisibility(View.GONE);
        }

        h.itemView.setOnClickListener(v -> mListener.onClick(s));
        h.itemView.setOnLongClickListener(v -> { mListener.onLongClick(s); return true; });

        if (mAnimateEntrance) {
            float dy = 24 * h.itemView.getContext().getResources().getDisplayMetrics().density;
            h.itemView.setAlpha(0f);
            h.itemView.setTranslationY(dy);
            h.itemView.animate().alpha(1f).translationY(0f)
                    .setStartDelay(position * 40L).setDuration(220)
                    .setInterpolator(new DecelerateInterpolator()).start();
        } else {
            h.itemView.setAlpha(1f);
            h.itemView.setTranslationY(0f);
        }
    }

    @NonNull
    private static String buildSummaryLine(@NonNull CallSummary s) {
        if (s.totalCallCount == 0 || s.lastCallType == null || s.lastCallType.isEmpty()) {
            return "No calls yet";
        }
        String prefix;
        switch (s.lastCallType) {
            case Constants.CALL_TYPE_OUTGOING: prefix = "↗ Outgoing"; break;
            case Constants.CALL_TYPE_MISSED:   prefix = "✕ Missed";   break;
            default:                           prefix = "↙ Incoming"; break;
        }
        String ts = DateUtils.formatConversationTimestamp(s.lastCallTimestamp);
        if (Constants.CALL_TYPE_MISSED.equals(s.lastCallType)) {
            return prefix + " · " + ts;
        }
        String dur = formatDuration(s.lastCallDuration);
        return dur.isEmpty() ? prefix + " · " + ts : prefix + " · " + dur + " · " + ts;
    }

    @NonNull
    private static String formatDuration(int seconds) {
        if (seconds <= 0) return "";
        int m = seconds / 60, s = seconds % 60;
        return m > 0 ? m + "m " + s + "s" : s + "s";
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        AvatarView avatar;
        TextView contactName, lastCallSummary, totalCalls, missedCalls;

        ViewHolder(@NonNull View v) {
            super(v);
            avatar          = v.findViewById(R.id.avatar);
            contactName     = v.findViewById(R.id.contact_name);
            lastCallSummary = v.findViewById(R.id.last_call_summary);
            totalCalls      = v.findViewById(R.id.total_calls);
            missedCalls     = v.findViewById(R.id.missed_calls);
        }
    }

    private static final DiffUtil.ItemCallback<CallSummary> DIFF =
            new DiffUtil.ItemCallback<CallSummary>() {
                @Override
                public boolean areItemsTheSame(@NonNull CallSummary a, @NonNull CallSummary b) {
                    return a.contactId == b.contactId;
                }
                @Override
                public boolean areContentsTheSame(@NonNull CallSummary a, @NonNull CallSummary b) {
                    return a.lastCallTimestamp == b.lastCallTimestamp
                            && a.totalCallCount == b.totalCallCount
                            && a.missedCallCount == b.missedCallCount;
                }
            };
}