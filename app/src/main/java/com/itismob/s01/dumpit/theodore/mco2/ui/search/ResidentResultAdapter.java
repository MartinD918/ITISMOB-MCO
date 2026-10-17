package com.itismob.s01.dumpit.theodore.mco2.ui.search;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Attending – Resident Search Result list (owner: Sanson). */
public class ResidentResultAdapter extends RecyclerView.Adapter<ResidentResultViewHolder> {

    public interface OnResidentClickListener {
        void onResidentClick(User resident);
    }

    private final List<User> residents = new ArrayList<>();
    private final Map<Long, String> names;
    private final long viewerId;
    private final OnResidentClickListener listener;
    private String surnameQuery = "";
    private String firstNameQuery = "";

    /**
     * @param names    user id → display name, to show the attending in charge
     * @param viewerId the logged-in attending, so their own residents get a "Yours" tag
     */
    public ResidentResultAdapter(Map<Long, String> names, long viewerId, OnResidentClickListener listener) {
        this.names = names;
        this.viewerId = viewerId;
        this.listener = listener;
    }

    /** New results plus what was typed, so the matching letters can be bolded. */
    public void setResults(List<User> results, String surnameQuery, String firstNameQuery) {
        residents.clear();
        residents.addAll(results);
        this.surnameQuery = surnameQuery;
        this.firstNameQuery = firstNameQuery;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ResidentResultViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_resident_result, parent, false);
        return new ResidentResultViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ResidentResultViewHolder holder, int position) {
        User resident = residents.get(position);
        holder.bindData(resident, names.get(resident.getAttendingId()),
                resident.getAttendingId() == viewerId, surnameQuery, firstNameQuery);
        holder.itemView.setOnClickListener(v -> listener.onResidentClick(resident));
    }

    @Override
    public int getItemCount() { return residents.size(); }
}
