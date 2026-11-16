package com.itismob.s01.dumpit.theodore.mco2.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.ui.notifications.PhoneNotifier;
import com.itismob.s01.dumpit.theodore.mco2.ui.notifications.ReminderAlarm;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.ui.auth.LoginActivity;

/**
 * Profile (owner: Navato). A header card (picture or initials, name, role, email) and
 * detail cards that depend on the role, then Edit profile and Log out.
 */
public class ProfileFragment extends Fragment {

    public static final String ARG_USER_ID = "userId";

    public static ProfileFragment newInstance(long userId) {
        ProfileFragment f = new ProfileFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_USER_ID, userId);
        f.setArguments(args);
        return f;
    }

    private View root;
    private UserRepository users;
    private long userId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        users = new UserRepository(requireContext());
        userId = getArguments() == null ? 0 : getArguments().getLong(ARG_USER_ID);

        // 1. Buttons: Edit only makes sense on your own profile.
        View editBtn = view.findViewById(R.id.editProfileBtn);
        boolean own = userId == new SessionManager(requireContext()).getUserId();
        editBtn.setVisibility(own ? View.VISIBLE : View.GONE);
        editBtn.setOnClickListener(v -> startActivity(new Intent(requireContext(), EditProfileActivity.class)));
        view.findViewById(R.id.logoutBtn).setVisibility(own ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.logoutBtn).setOnClickListener(v -> confirmLogout());
    }

    @Override
    public void onResume() {
        super.onResume();
        bind();     // refresh after Edit Profile saves
    }

    private void bind() {
        User u = users.getUser(userId);
        if (u == null) return;

        // 1. Header card.
        AttUi.bindAvatar(root.findViewById(R.id.profileAvatar), u);
        ((TextView) root.findViewById(R.id.profileNameTv)).setText(u.getDisplayName());
        AttUi.paintRole((TextView) root.findViewById(R.id.profileRoleTv), u.getRole());
        ((TextView) root.findViewById(R.id.profileEmailTv)).setText(u.getEmail());

        // 2. Detail cards. Admins have no clinical profile, so those cards are hidden for them.
        boolean clinical = !u.isAdmin();
        setVisible(clinical, R.id.proHeading, R.id.proCard, R.id.eduHeading, R.id.eduCard, R.id.certHeading, R.id.certCard);
        if (!clinical) return;

        ViewGroup pro = root.findViewById(R.id.proLl);
        pro.removeAllViews();
        AttUi.addField(pro, getString(R.string.profile_label_specialty), u.getSpecialty());
        ViewGroup edu = root.findViewById(R.id.eduLl);
        edu.removeAllViews();

        if (u.isAttending()) {
            AttUi.addField(pro, getString(R.string.profile_label_subspecialty), u.getSubSpecialty());
            AttUi.addField(pro, getString(R.string.profile_label_experience),
                    getResources().getQuantityString(R.plurals.profile_years_fmt, u.getYearsExperience(), u.getYearsExperience()));
            AttUi.addField(pro, getString(R.string.profile_label_hospitals),
                    u.getHospitalAffiliations() == null ? "" : u.getHospitalAffiliations().replaceAll("\\s*;\\s*", "\n"));
        } else {
            AttUi.addField(pro, getString(R.string.profile_label_year), getString(R.string.year_level_fmt, u.getYearLevel()));
            AttUi.addField(pro, getString(R.string.profile_label_rotation), u.getRotation());
            User supervisor = u.getAttendingId() == 0 ? null : users.getUser(u.getAttendingId());
            AttUi.addField(pro, getString(R.string.profile_label_supervisor),
                    supervisor == null ? getString(R.string.profile_unassigned) : supervisor.getDisplayName());
        }

        AttUi.addField(edu, getString(R.string.profile_label_school), u.getMedicalSchool());
        AttUi.addField(edu, getString(R.string.profile_label_residency), u.getResidencyTraining());
        if (u.isAttending()) {
            AttUi.addField(edu, getString(R.string.profile_label_fellowship), u.getFellowshipTraining());
        }

        // 3. Certifications as read-only chips.
        ChipGroup certs = root.findViewById(R.id.certCg);
        certs.removeAllViews();
        for (String cert : u.getCertifications()) {
            if (cert.trim().isEmpty()) continue;
            Chip chip = (Chip) LayoutInflater.from(requireContext()).inflate(R.layout.item_att_cert_chip, certs, false);
            chip.setText(cert);
            chip.setCloseIconVisible(false);
            chip.setClickable(false);
            certs.addView(chip);
        }
        root.findViewById(R.id.certEmptyTv).setVisibility(certs.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void setVisible(boolean visible, int... ids) {
        for (int id : ids) root.findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_logout_title)
                .setMessage(R.string.profile_logout_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.profile_logout, (d, w) -> {
                    // 1. Forget the session, 2. start fresh at the login screen.
                    new SessionManager(requireContext()).logout();
                    PhoneNotifier.clearAll(requireContext());
                    ReminderAlarm.cancel(requireContext());
                    Intent intent = new Intent(requireContext(), LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .show();
    }
}
