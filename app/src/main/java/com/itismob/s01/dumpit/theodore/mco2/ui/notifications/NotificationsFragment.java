package com.itismob.s01.dumpit.theodore.mco2.ui.notifications;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.itismob.s01.dumpit.theodore.mco2.MainActivity;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.NotificationRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.cases.CaseDetailActivity;
import com.itismob.s01.dumpit.theodore.mco2.ui.review.CaseReviewActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Notifications & Reminders page (owner: Sanson) — a Facebook-style list, no system push.
 * Residents: incomplete-log reminders, approved / flagged notices, evaluation reminders.
 * Attendings: new or revised cases waiting for their review.
 * Tapping marks the item read and opens the related case.
 */
public class NotificationsFragment extends Fragment {

    private NotificationRepository repo;
    private User user;
    private NotificationAdapter adapter;
    private RecyclerView notificationsRv;
    private LinearLayout emptyLayout;
    private TextView emptyTitleTv, emptyBodyTv;
    private Chip unreadChip;
    private MaterialButton markAllBtn;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = new NotificationRepository(requireContext());
        user = new UserRepository(requireContext()).getUser(new SessionManager(requireContext()).getUserId());

        notificationsRv = view.findViewById(R.id.notificationsRv);
        emptyLayout = view.findViewById(R.id.emptyLayout);
        emptyTitleTv = view.findViewById(R.id.emptyTitleTv);
        emptyBodyTv = view.findViewById(R.id.emptyBodyTv);
        unreadChip = view.findViewById(R.id.unreadChip);
        markAllBtn = view.findViewById(R.id.markAllBtn);

        // 1. List with "New" / "Earlier" sections.
        adapter = new NotificationAdapter(getString(R.string.notif_section_new),
                getString(R.string.notif_section_earlier), this::openNotification);
        notificationsRv.setLayoutManager(new LinearLayoutManager(requireContext()));
        notificationsRv.setAdapter(adapter);

        // 2. All / Unread filter and "Mark all as read".
        unreadChip.setOnCheckedChangeListener((chip, checked) -> refresh());
        markAllBtn.setOnClickListener(v -> {
            repo.markAllRead(user.getId());
            PhoneNotifier.clearAll(requireContext());
            Toast.makeText(requireContext(), R.string.notif_marked_all, Toast.LENGTH_SHORT).show();
            refresh();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // New reminders may be due since the last visit (e.g. a log saved without its outcome).
        ReminderGenerator.run(requireContext(), user);
        refresh();
    }

    private void refresh() {
        // 1. Load, then keep only unread when that chip is on.
        List<AppNotification> all = repo.getForUser(user.getId());
        int unread = 0;
        for (AppNotification n : all) if (!n.isRead()) unread++;
        List<AppNotification> shown = all;
        if (unreadChip.isChecked()) {
            shown = new ArrayList<>();
            for (AppNotification n : all) if (!n.isRead()) shown.add(n);
        }
        adapter.setNotifications(shown);

        // 2. Header controls and empty state.
        unreadChip.setText(getString(R.string.notif_filter_unread_fmt, unread));
        markAllBtn.setEnabled(unread > 0);
        boolean empty = shown.isEmpty();
        emptyLayout.setVisibility(empty ? View.VISIBLE : View.GONE);
        notificationsRv.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyTitleTv.setText(R.string.notif_empty_title);
        emptyBodyTv.setText(unreadChip.isChecked() && !all.isEmpty()
                ? R.string.notif_empty_unread : R.string.notif_empty_body);

        // 3. Keep the red badge on the task bar in step.
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).refreshNotificationBadge();
    }

    /** Marks the item read and goes to what it is about. */
    private void openNotification(AppNotification n) {
        if (!n.isRead()) repo.markRead(n.getId());

        // 1. Evaluation reminder → the resident's dashboard (shows the countdown).
        if (!n.hasCase()) {
            if (AppNotification.TYPE_EVALUATION.equals(n.getType()) && getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showTab(R.id.nav_dashboard);
            } else {
                refresh();
            }
            return;
        }

        // 2. Case notifications → review screen (attending, still pending) or case details.
        PatientCase c = new CaseRepository(requireContext()).getCase(n.getCaseNumber());
        if (c == null) {
            Toast.makeText(requireContext(), R.string.notif_case_gone, Toast.LENGTH_SHORT).show();
            refresh();
            return;
        }
        Intent intent;
        if (user.isAttending() && c.isPending()) {
            intent = new Intent(requireContext(), CaseReviewActivity.class);
            intent.putExtra(CaseReviewActivity.EXTRA_CASE_NUMBER, c.getCaseNumber());
        } else {
            intent = new Intent(requireContext(), CaseDetailActivity.class);
            intent.putExtra(CaseDetailActivity.EXTRA_CASE_NUMBER, c.getCaseNumber());
        }
        startActivity(intent);
    }
}
