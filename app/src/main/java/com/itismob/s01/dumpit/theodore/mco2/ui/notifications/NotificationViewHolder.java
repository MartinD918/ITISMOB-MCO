package com.itismob.s01.dumpit.theodore.mco2.ui.notifications;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;
import com.itismob.s01.dumpit.theodore.mco2.util.RelativeTime;

/** One row of item_notification.xml: coloured type icon, title, message, time, unread dot. */
public class NotificationViewHolder extends RecyclerView.ViewHolder {

    private final MaterialCardView card;
    private final ImageView typeIv;
    private final TextView titleTv, messageTv, timeTv;
    private final View unreadDot;

    public NotificationViewHolder(@NonNull View itemView) {
        super(itemView);
        card = itemView.findViewById(R.id.notificationCard);
        typeIv = itemView.findViewById(R.id.typeIv);
        titleTv = itemView.findViewById(R.id.titleTv);
        messageTv = itemView.findViewById(R.id.messageTv);
        timeTv = itemView.findViewById(R.id.timeTv);
        unreadDot = itemView.findViewById(R.id.unreadDot);
    }

    public void bindData(AppNotification n, long now) {
        android.content.Context ctx = itemView.getContext();

        // 1. Icon and colours depend on the kind of notification.
        int icon, tint, tile;
        switch (n.getType()) {
            case AppNotification.TYPE_APPROVED:
                icon = R.drawable.ic_check_circle; tint = R.color.status_approved; tile = R.color.status_approved_bg;
                break;
            case AppNotification.TYPE_FLAGGED:
                icon = R.drawable.ic_flag; tint = R.color.status_flagged; tile = R.color.status_flagged_bg;
                break;
            case AppNotification.TYPE_INCOMPLETE:
                icon = R.drawable.ic_warning; tint = R.color.status_pending; tile = R.color.status_pending_bg;
                break;
            case AppNotification.TYPE_EVALUATION:
                icon = R.drawable.ic_event; tint = R.color.mv_secondary; tile = R.color.mv_secondary_container;
                break;
            default: // TYPE_NEW_CASE
                icon = R.drawable.ic_inbox; tint = R.color.mv_primary; tile = R.color.mv_primary_container;
        }
        typeIv.setImageResource(icon);
        typeIv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, tint)));
        typeIv.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, tile)));

        // 2. Text.
        titleTv.setText(n.getTitle());
        messageTv.setText(n.getMessage());
        timeTv.setText(RelativeTime.format(n.getCreatedAt(), now));

        // 3. Unread: tinted card, bold title, red dot.
        boolean unread = !n.isRead();
        card.setCardBackgroundColor(ContextCompat.getColor(ctx, unread ? R.color.mv_unread_bg : R.color.mv_surface));
        titleTv.setTypeface(null, unread ? Typeface.BOLD : Typeface.NORMAL);
        timeTv.setTextColor(ContextCompat.getColor(ctx, unread ? R.color.mv_primary : R.color.mv_text_muted));
        unreadDot.setVisibility(unread ? View.VISIBLE : View.GONE);
    }
}
