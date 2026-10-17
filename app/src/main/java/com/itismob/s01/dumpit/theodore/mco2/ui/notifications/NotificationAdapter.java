package com.itismob.s01.dumpit.theodore.mco2.ui.notifications;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;

import java.util.ArrayList;
import java.util.List;

/**
 * Notifications list with two sections like Facebook: "New" (unread) then "Earlier" (read),
 * each newest first. Uses two view types: a section header and a notification row.
 */
public class NotificationAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(AppNotification notification);
    }

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;

    /** Each row is either a String (section title) or an AppNotification. */
    private final List<Object> rows = new ArrayList<>();
    private final OnNotificationClickListener listener;
    private final String newLabel, earlierLabel;
    private long now;

    public NotificationAdapter(String newLabel, String earlierLabel, OnNotificationClickListener listener) {
        this.newLabel = newLabel;
        this.earlierLabel = earlierLabel;
        this.listener = listener;
    }

    /** @param notifications newest first, as NotificationRepository returns them */
    public void setNotifications(List<AppNotification> notifications) {
        rows.clear();
        now = System.currentTimeMillis();
        List<AppNotification> unread = new ArrayList<>(), read = new ArrayList<>();
        for (AppNotification n : notifications) (n.isRead() ? read : unread).add(n);
        if (!unread.isEmpty()) {
            rows.add(newLabel);
            rows.addAll(unread);
        }
        if (!read.isEmpty()) {
            rows.add(earlierLabel);
            rows.addAll(read);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position) instanceof String ? TYPE_HEADER : TYPE_ITEM;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderViewHolder(inflater.inflate(R.layout.item_notification_header, parent, false));
        }
        return new NotificationViewHolder(inflater.inflate(R.layout.item_notification, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Object row = rows.get(position);
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).headerTv.setText((String) row);
            return;
        }
        AppNotification n = (AppNotification) row;
        ((NotificationViewHolder) holder).bindData(n, now);
        holder.itemView.setOnClickListener(v -> listener.onNotificationClick(n));
    }

    @Override
    public int getItemCount() { return rows.size(); }

    /** Holds a "New" / "Earlier" title. */
    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        final TextView headerTv;

        HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            headerTv = itemView.findViewById(R.id.headerTv);
        }
    }
}
