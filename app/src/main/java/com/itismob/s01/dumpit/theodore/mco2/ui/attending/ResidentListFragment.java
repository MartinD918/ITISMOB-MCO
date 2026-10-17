package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Attending – Resident List (owner: Navato). The residents assigned to the logged-in attending,
 * each with their case count and how many cases are waiting for review. Tap → ResidentDetailActivity.
 */
public class ResidentListFragment extends Fragment {

    private TextView countTv;
    private RecyclerView residentsRv;
    private View emptyState;
    private ResidentAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_resident_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        countTv = view.findViewById(R.id.residentCountTv);
        residentsRv = view.findViewById(R.id.residentsRv);
        emptyState = view.findViewById(R.id.emptyState);
        AttUi.bindEmpty(emptyState, R.drawable.ic_group, R.string.att_residents_empty_title,
                R.string.att_residents_empty_message);

        adapter = new ResidentAdapter(this::openResident);
        residentsRv.setLayoutManager(new LinearLayoutManager(requireContext()));
        residentsRv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        // 1. My residents, and every case they logged.
        long attendingId = new SessionManager(requireContext()).getUserId();
        List<User> residents = new UserRepository(requireContext()).getResidentsOf(attendingId);
        List<PatientCase> cases = new CaseRepository(requireContext()).getCasesForAttending(attendingId);

        // 2. Count total and pending cases per resident.
        Map<Long, Integer> total = new HashMap<>();
        Map<Long, Integer> pending = new HashMap<>();
        for (PatientCase c : cases) {
            total.put(c.getResidentId(), total.getOrDefault(c.getResidentId(), 0) + 1);
            if (c.isPending()) pending.put(c.getResidentId(), pending.getOrDefault(c.getResidentId(), 0) + 1);
        }
        List<ResidentAdapter.Item> items = new ArrayList<>();
        for (User r : residents) {
            items.add(new ResidentAdapter.Item(r, total.getOrDefault(r.getId(), 0), pending.getOrDefault(r.getId(), 0)));
        }

        // 3. Show them (or the empty state).
        adapter.setItems(items);
        countTv.setText(getResources().getQuantityString(R.plurals.att_residents_header_fmt, items.size(), items.size()));
        emptyState.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        residentsRv.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void openResident(User resident) {
        Intent intent = new Intent(requireContext(), ResidentDetailActivity.class);
        intent.putExtra(ResidentDetailActivity.EXTRA_RESIDENT_ID, resident.getId());
        startActivity(intent);
    }
}
