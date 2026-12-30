package com.shadowvault.ui.calllog;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.models.CallLog;
import com.shadowvault.utils.DateUtils;
import java.util.List;

/** Level 2 adapter — one row per individual call. */
public class CallLogAdapter extends ListAdapter<CallLog, CallLogAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onDial(@NonNull CallLog callLog);
        void onLongPress(@NonNull CallLog callLog);
    }

    private final OnItemClickListener mListener;
    private boolean mAnimateEntrance = false;

    public CallLogAdapter(@NonNull OnItemClickListener listener) {
        super(DIFF);
        mListener = listener;
    }

    @Override
    public void onCurrentListChanged(@NonNull List<CallLog> prev, @NonNull List<CallLog> curr) {
        mAnimateEntrance = prev.isEmpty() && !curr.isEmpty();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_call_log, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        CallLog cl = getItem(position);

        // ── Icon circle colour ───────────────────────────────────────────────
        int tint;
        int iconRes;
        switch (cl.callType) {
            case Constants.CALL_TYPE_OUTGOING:
                tint    = ContextCompat.getColor(h.itemView.getContext(), R.color.sv_blue);
                iconRes = R.drawable.ic_call_outgoing;
                break;
            case Constants.CALL_TYPE_MISSED:
                tint    = ContextCompat.getColor(h.itemView.getContext(), R.color.error);
                iconRes = R.drawable.ic_call_missed;
                break;
            default:
                tint    = ContextCompat.getColor(h.itemView.getContext(), R.color.sv_accent_green);
                iconRes = R.drawable.ic_call_incoming;
                break;
        }
        h.iconContainer.getBackground().setTint(tint);
        h.callTypeIcon.setImageResource(iconRes);

        // ── Text ─────────────────────────────────────────────────────────────
        String typeLabel;
        switch (cl.callType) {
            case Constants.CALL_TYPE_OUTGOING: typeLabel = "Outgoing"; break;
            case Constants.CALL_TYPE_MISSED:   typeLabel = "Missed";   break;
            default:                           typeLabel = "Incoming"; break;
        }
        h.callTypeDate.setText(typeLabel + " · " +
                DateUtils.formatDateSeparator(cl.timestamp));

        String timeStr = DateUtils.formatBubbleTime(cl.timestamp);
        if (Constants.CALL_TYPE_MISSED.equals(cl.callType)) {
            h.callTimeDuration.setText(timeStr + " · Missed");
        } else {
            String dur = formatDuration(cl.durationSeconds);
            h.callTimeDuration.setText(dur.isEmpty() ? timeStr : timeStr + " · " + dur);
        }

        // ── Colour the missed type label red ─────────────────────────────────
        if (Constants.CALL_TYPE_MISSED.equals(cl.callType)) {
            h.callTypeDate.setTextColor(ColorStateList.valueOf(tint));
        } else {
            h.callTypeDate.setTextColor(h.defaultTextColor);
        }

        // ── Callbacks ────────────────────────────────────────────────────────
        h.btnCallBack.setOnClickListener(v -> mListener.onDial(cl));
        h.itemView.setOnLongClickListener(v -> { mListener.onLongPress(cl); return true; });
        // System-only entries (id <= 0) can't be deleted individually
        h.itemView.setOnLongClickListener(cl.id > 0
                ? v -> { mListener.onLongPress(cl); return true; }
                : null);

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
    private static String formatDuration(int seconds) {
        if (seconds <= 0) return "";
        int m = seconds / 60, s = seconds % 60;
        return m > 0 ? m + "m " + s + "s" : s + "s";
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        FrameLayout iconContainer;
        ImageView callTypeIcon;
        TextView callTypeDate, callTimeDuration;
        ImageButton btnCallBack;
        ColorStateList defaultTextColor;

        ViewHolder(@NonNull View v) {
            super(v);
            iconContainer   = v.findViewById(R.id.icon_container);
            callTypeIcon    = v.findViewById(R.id.call_type_icon);
            callTypeDate    = v.findViewById(R.id.call_type_date);
            callTimeDuration = v.findViewById(R.id.call_time_duration);
            btnCallBack     = v.findViewById(R.id.btn_call_back);
            defaultTextColor = callTypeDate.getTextColors();
        }
    }

    private static final DiffUtil.ItemCallback<CallLog> DIFF =
            new DiffUtil.ItemCallback<CallLog>() {
                @Override
                public boolean areItemsTheSame(@NonNull CallLog a, @NonNull CallLog b) {
                    return a.id == b.id;
                }
                @Override
                public boolean areContentsTheSame(@NonNull CallLog a, @NonNull CallLog b) {
                    return a.durationSeconds == b.durationSeconds
                            && a.callType.equals(b.callType)
                            && a.timestamp == b.timestamp;
                }
            };
}