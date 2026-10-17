package com.itismob.s01.dumpit.theodore.mco2.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.util.UserFilter;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin – User Management. Every account with a role filter and a search box; tap a row to
 * edit it, or use the "Add account" button to create one.
 */
public class UserManagementFragment extends Fragment {

    private TextInputEditText searchEt;
    private ChipGroup roleCg;
    private TextView countTv;
    private RecyclerView usersRv;
    private View emptyState;
    private UserAdapter adapter;
    private UserRepository users;
    private List<User> allUsers = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_user_management, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        users = new UserRepository(requireContext());
        searchEt = view.findViewById(R.id.searchEt);
        roleCg = view.findViewById(R.id.roleCg);
        countTv = view.findViewById(R.id.userCountTv);
        usersRv = view.findViewById(R.id.usersRv);
        emptyState = view.findViewById(R.id.emptyState);
        AttUi.bindEmpty(emptyState, R.drawable.ic_group, R.string.admin_users_empty_title, R.string.admin_users_empty_message);

        adapter = new UserAdapter(this::openUser);
        usersRv.setLayoutManager(new LinearLayoutManager(requireContext()));
        usersRv.setAdapter(adapter);

        // Search and role chips both re-filter the same list.
        searchEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilter(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        roleCg.setOnCheckedStateChangeListener((group, checkedIds) -> applyFilter());
        view.findViewById(R.id.addAccountFab).setOnClickListener(
                v -> startActivity(new Intent(requireContext(), AddAccountActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        allUsers = users.getAllUsers();      // fresh after Add / Edit
        applyFilter();
    }

    private void applyFilter() {
        // 1. Which role chip is on?
        int checked = roleCg.getCheckedChipId();
        String role = checked == R.id.chipResidents ? User.ROLE_RESIDENT
                : checked == R.id.chipAttendings ? User.ROLE_ATTENDING
                : checked == R.id.chipAdmins ? User.ROLE_ADMIN : null;

        // 2. Filter by role + search text and show the result.
        String query = searchEt.getText() == null ? "" : searchEt.getText().toString();
        List<User> shown = UserFilter.filter(allUsers, role, query);
        adapter.setUsers(shown);
        countTv.setText(getResources().getQuantityString(R.plurals.admin_users_count_fmt, shown.size(), shown.size()));
        emptyState.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        usersRv.setVisibility(shown.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void openUser(User user) {
        Intent intent = new Intent(requireContext(), EditUserActivity.class);
        intent.putExtra(EditUserActivity.EXTRA_USER_ID, user.getId());
        startActivity(intent);
    }
}
