package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.ArrayList;
import java.util.List;

/** Rows of the attending's Resident List (owner: Navato): one card per resident. */
public class ResidentAdapter extends RecyclerView.Adapter<ResidentViewHolder> {

    /** A resident plus the two numbers shown on the row. */
    public static class Item {
        private final User resident;
        private final int caseCount;
        private final int pendingCount;

        public Item(User resident, int caseCount, int pendingCount) {
            this.resident = resident;
            this.caseCount = caseCount;
            this.pendingCount = pendingCount;
        }

        public User getResident() { return resident; }
        public int getCaseCount() { return caseCount; }
        public int getPendingCount() { return pendingCount; }
    }

    public interface OnResidentClickListener {
        void onResidentClick(User resident);
    }

    private final List<Item> items = new ArrayList<>();
    private final OnResidentClickListener listener;

    public ResidentAdapter(OnResidentClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<Item> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ResidentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_resident, parent, false);
        return new ResidentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ResidentViewHolder holder, int position) {
        Item item = items.get(position);
        holder.bindData(item);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onResidentClick(item.getResident());
        });
    }

    @Override
    public int getItemCount() { return items.size(); }
}
