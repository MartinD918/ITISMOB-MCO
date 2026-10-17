package com.itismob.s01.dumpit.theodore.mco2.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The one case row used by every case list (My Cases, search results, review queue,
 * resident case history). Never shows the patient name, so it is safe in attending views.
 */
public class CaseAdapter extends RecyclerView.Adapter<CaseViewHolder> {

    public interface OnCaseClickListener {
        void onCaseClick(PatientCase patientCase);
    }

    private final List<PatientCase> cases = new ArrayList<>();
    private final Map<Long, String> names;      // user id → "Dr. First Last"
    private final boolean showResident;
    private final OnCaseClickListener listener;

    /**
     * @param names        display names for residents and attendings (see UiUtils.nameMap)
     * @param showResident true in attending/admin lists to show "Resident: Dr. X" on each row
     */
    public CaseAdapter(Map<Long, String> names, boolean showResident, OnCaseClickListener listener) {
        this.names = names;
        this.showResident = showResident;
        this.listener = listener;
    }

    public void setCases(List<PatientCase> newCases) {
        cases.clear();
        cases.addAll(newCases);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CaseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_case, parent, false);
        return new CaseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CaseViewHolder holder, int position) {
        PatientCase c = cases.get(position);
        holder.bindData(c, names, showResident);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onCaseClick(c);
        });
    }

    @Override
    public int getItemCount() { return cases.size(); }
}
