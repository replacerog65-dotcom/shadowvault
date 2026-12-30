package com.shadowvault.ui.inbox;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ActionMode;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.shadowvault.Constants;
import com.shadowvault.R;
import com.shadowvault.models.Message;
import com.shadowvault.utils.DateUtils;
import java.util.List;
import java.util.Objects;

public class MessageBubbleAdapter extends ListAdapter<MessageBubbleAdapter.ThreadItem,
        RecyclerView.ViewHolder> {

    private static final int TYPE_SEPARATOR = 0;
    private static final int TYPE_RECEIVED  = 1;
    private static final int TYPE_SENT      = 2;
    private static final int TYPE_FAILED    = 3;

    public interface OnDeleteListener {
        void onDelete(int messageId);
    }

    public interface OnRetryListener {
        void onRetry(int messageId);
    }

    private final OnDeleteListener mDeleteListener;
    private final OnRetryListener mRetryListener;
    private ActionMode mActionMode;
    private boolean mAnimateEntrance = false;

    public MessageBubbleAdapter(@NonNull OnDeleteListener deleteListener,
                                 @NonNull OnRetryListener retryListener) {
        super(DIFF);
        mDeleteListener = deleteListener;
        mRetryListener  = retryListener;
    }

    @Override
    public void onCurrentListChanged(@NonNull List<ThreadItem> previousList,
                                     @NonNull List<ThreadItem> currentList) {
        mAnimateEntrance = previousList.isEmpty() && !currentList.isEmpty();
    }

    // ── Thread item types ────────────────────────────────────────────────────

    public interface ThreadItem {}

    public static class Separator implements ThreadItem {
        public final String label;
        public Separator(@NonNull String label) { this.label = label; }
    }

    public static class MessageItem implements ThreadItem {
        public final Message message;
        public MessageItem(@NonNull Message message) { this.message = message; }
    }

    // ── Adapter ──────────────────────────────────────────────────────────────

    @Override
    public int getItemViewType(int position) {
        ThreadItem item = getItem(position);
        if (item instanceof Separator) return TYPE_SEPARATOR;
        String dir = ((MessageItem) item).message.direction;
        if (Constants.DIRECTION_OUTGOING_FAILED.equals(dir)) return TYPE_FAILED;
        if (Constants.DIRECTION_OUTGOING.equals(dir))        return TYPE_SENT;
        return TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case TYPE_SEPARATOR:
                return new SeparatorHolder(inf.inflate(R.layout.item_date_separator, parent, false));
            case TYPE_SENT:
                return new BubbleHolder(inf.inflate(R.layout.item_message_sent, parent, false));
            case TYPE_FAILED:
                return new BubbleHolder(inf.inflate(R.layout.item_message_failed, parent, false));
            default:
                return new BubbleHolder(inf.inflate(R.layout.item_message_bubble, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ThreadItem item = getItem(position);
        if (holder instanceof SeparatorHolder) {
            ((SeparatorHolder) holder).label.setText(((Separator) item).label);
            return;
        }
        Message msg = ((MessageItem) item).message;
        BubbleHolder bh = (BubbleHolder) holder;
        bh.body.setText(msg.body);
        String time = DateUtils.formatBubbleTime(msg.timestamp);
        bh.time.setText(time);

        // Sent tick icon (only present in the sent layout via optional field)
        if (bh.tick != null) {
            bh.tick.setVisibility(View.VISIBLE);
        }

        boolean isSent = !Constants.DIRECTION_INCOMING.equals(msg.direction);
        int cdRes = isSent ? R.string.message_sent_description : R.string.message_content_description;
        bh.itemView.setContentDescription(
                bh.itemView.getContext().getString(cdRes, time, msg.body));

        if (Constants.DIRECTION_OUTGOING_FAILED.equals(msg.direction)) {
            bh.itemView.setOnClickListener(v -> mRetryListener.onRetry(msg.id));
        } else {
            bh.itemView.setOnClickListener(null);
        }
        bh.itemView.setOnLongClickListener(v -> startActionMode(v.getContext(), msg));

        if (mAnimateEntrance) {
            float dy = 24 * bh.itemView.getContext().getResources().getDisplayMetrics().density;
            bh.itemView.setAlpha(0f);
            bh.itemView.setTranslationY(dy);
            bh.itemView.animate()
                    .alpha(1f).translationY(0f)
                    .setStartDelay(position * 30L)
                    .setDuration(200)
                    .setInterpolator(new OvershootInterpolator(1.5f))
                    .start();
        } else {
            bh.itemView.setAlpha(1f);
            bh.itemView.setTranslationY(0f);
        }
    }

    private boolean startActionMode(@NonNull Context ctx, @NonNull Message msg) {
        if (mActionMode != null) return false;
        mActionMode = ((AppCompatActivity) ctx).startSupportActionMode(
                new ActionMode.Callback() {
                    @Override public boolean onCreateActionMode(ActionMode mode, android.view.Menu menu) {
                        mode.getMenuInflater().inflate(R.menu.message_context_menu, menu);
                        return true;
                    }
                    @Override public boolean onPrepareActionMode(ActionMode mode, android.view.Menu menu) {
                        return false;
                    }
                    @Override public boolean onActionItemClicked(ActionMode mode, android.view.MenuItem item) {
                        int id = item.getItemId();
                        if (id == R.id.action_copy) {
                            ClipboardManager cm = (ClipboardManager)
                                    ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(ClipData.newPlainText("message", msg.body));
                            mode.finish();
                            return true;
                        } else if (id == R.id.action_delete) {
                            mDeleteListener.onDelete(msg.id);
                            mode.finish();
                            return true;
                        }
                        return false;
                    }
                    @Override public void onDestroyActionMode(ActionMode mode) {
                        mActionMode = null;
                    }
                });
        return true;
    }

    // ── ViewHolders ───────────────────────────────────────────────────────────

    static class SeparatorHolder extends RecyclerView.ViewHolder {
        TextView label;
        SeparatorHolder(@NonNull View v) {
            super(v);
            label = v.findViewById(R.id.separator_label);
        }
    }

    static class BubbleHolder extends RecyclerView.ViewHolder {
        TextView body, time;
        ImageView tick; // null for received and failed layouts (not present)

        BubbleHolder(@NonNull View v) {
            super(v);
            body = v.findViewById(R.id.message_body);
            time = v.findViewById(R.id.message_time);
            tick = v.findViewById(R.id.message_tick); // optional
        }
    }

    // ── DiffUtil ──────────────────────────────────────────────────────────────

    private static final DiffUtil.ItemCallback<ThreadItem> DIFF =
            new DiffUtil.ItemCallback<ThreadItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull ThreadItem a, @NonNull ThreadItem b) {
                    if (a.getClass() != b.getClass()) return false;
                    if (a instanceof Separator)
                        return ((Separator) a).label.equals(((Separator) b).label);
                    return ((MessageItem) a).message.id == ((MessageItem) b).message.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull ThreadItem a, @NonNull ThreadItem b) {
                    if (a instanceof Separator) return areItemsTheSame(a, b);
                    Message ma = ((MessageItem) a).message;
                    Message mb = ((MessageItem) b).message;
                    return ma.body.equals(mb.body)
                            && ma.isRead == mb.isRead
                            && Objects.equals(ma.direction, mb.direction);
                }
            };
}