package com.itismob.s01.dumpit.theodore.mco2.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.ResidentDetailActivity;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.AccountValidator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Admin – Edit User. Reassign a role, change a resident's year level, assign the supervising
 * attending, and deactivate or reactivate the account (with a confirmation).
 */
public class EditUserActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "user_id";

    private final List<String> roles = Arrays.asList(User.ROLE_RESIDENT, User.ROLE_ATTENDING, User.ROLE_ADMIN);

    private UserRepository users;
    private User user;
    private boolean isSelf;
    private List<User> attendings = new ArrayList<>();

    private TextInputLayout roleTil, yearTil, supervisorTil;
    private MaterialAutoCompleteTextView roleAc, yearAc, supervisorAc;
    private View residentGroup;
    private MaterialButton toggleActiveBtn;

    private String chosenRole = "";
    private int chosenYear = 0;
    private long chosenSupervisorId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_edit_user);
        UiUtils.setupScreen(this, getString(R.string.admin_edit_title), true);

        // 1. Which account? (Bad id → close.)
        users = new UserRepository(this);
        user = users.getUser(getIntent().getLongExtra(EXTRA_USER_ID, 0));
        if (user == null) {
            Toast.makeText(this, R.string.admin_edit_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        isSelf = user.getId() == new SessionManager(this).getUserId();
        attendings = users.getAttendings();

        roleTil = findViewById(R.id.roleTil);
        yearTil = findViewById(R.id.yearTil);
        supervisorTil = findViewById(R.id.supervisorTil);
        roleAc = findViewById(R.id.roleAc);
        yearAc = findViewById(R.id.yearAc);
        supervisorAc = findViewById(R.id.supervisorAc);
        residentGroup = findViewById(R.id.residentGroup);
        toggleActiveBtn = findViewById(R.id.toggleActiveBtn);

        bindHeader();
        setUpRoleSection();
        bindStatus();
        findViewById(R.id.cancelBtn).setOnClickListener(v -> finish());
        findViewById(R.id.saveBtn).setOnClickListener(v -> save());
        toggleActiveBtn.setOnClickListener(v -> confirmToggleActive());
    }

    // ---- header -------------------------------------------------------------------------

    private void bindHeader() {
        AttUi.bindAvatar(findViewById(R.id.userAvatar), user);
        ((TextView) findViewById(R.id.userNameTv)).setText(AttUi.nameOf(user));
        ((TextView) findViewById(R.id.userEmailTv)).setText(user.getEmail());
        AttUi.paintRole(findViewById(R.id.userRoleTv), user.getRole());
        TextView inactive = findViewById(R.id.userInactiveTv);
        inactive.setVisibility(user.isActive() ? View.GONE : View.VISIBLE);
        AttUi.paintBad(inactive, getString(R.string.admin_users_deactivated));

        View viewResident = findViewById(R.id.viewResidentBtn);
        viewResident.setVisibility(user.isResident() ? View.VISIBLE : View.GONE);
        viewResident.setOnClickListener(v -> {
            Intent intent = new Intent(this, ResidentDetailActivity.class);
            intent.putExtra(ResidentDetailActivity.EXTRA_RESIDENT_ID, user.getId());
            startActivity(intent);
        });
    }

    // ---- role and assignment ------------------------------------------------------------

    private void setUpRoleSection() {
        // 1. Role dropdown, set to the current role. You cannot demote yourself.
        chosenRole = user.getRole();
        UiUtils.setDropdown(roleAc, Arrays.asList(getString(R.string.admin_role_resident),
                getString(R.string.admin_role_attending), getString(R.string.admin_role_admin)));
        roleAc.setText(roleLabel(chosenRole), false);
        roleAc.setOnItemClickListener((parent, v, position, id) -> {
            chosenRole = roles.get(position);
            roleTil.setError(null);
            residentGroup.setVisibility(User.ROLE_RESIDENT.equals(chosenRole) ? View.VISIBLE : View.GONE);
        });
        if (isSelf) {
            roleTil.setEnabled(false);
            ((TextView) findViewById(R.id.roleNoteTv)).setText(R.string.admin_edit_role_locked);
        }

        // 2. Resident fields: year level and supervising attending.
        chosenYear = user.getYearLevel();
        chosenSupervisorId = user.getAttendingId();
        UiUtils.setDropdown(yearAc, Arrays.asList(getString(R.string.year_level_fmt, 1), getString(R.string.year_level_fmt, 2),
                getString(R.string.year_level_fmt, 3), getString(R.string.year_level_fmt, 4)));
        if (AccountValidator.isValidYearLevel(chosenYear)) yearAc.setText(getString(R.string.year_level_fmt, chosenYear), false);
        yearAc.setOnItemClickListener((parent, v, position, id) -> {
            chosenYear = position + 1;
            yearTil.setError(null);
        });
        List<String> names = new ArrayList<>();
        for (User a : attendings) {
            names.add(a.getDisplayName());
            if (a.getId() == chosenSupervisorId) supervisorAc.setText(a.getDisplayName(), false);
        }
        UiUtils.setDropdown(supervisorAc, names);
        supervisorAc.setOnItemClickListener((parent, v, position, id) -> {
            chosenSupervisorId = attendings.get(position).getId();
            supervisorTil.setError(null);
        });
        residentGroup.setVisibility(User.ROLE_RESIDENT.equals(chosenRole) ? View.VISIBLE : View.GONE);
    }

    private String roleLabel(String role) {
        return getString(User.ROLE_ATTENDING.equals(role) ? R.string.admin_role_attending
                : User.ROLE_ADMIN.equals(role) ? R.string.admin_role_admin : R.string.admin_role_resident);
    }

    private void save() {
        // 1. A resident needs a year level and a supervising attending.
        boolean toResident = User.ROLE_RESIDENT.equals(chosenRole);
        yearTil.setError(null);
        supervisorTil.setError(null);
        roleTil.setError(null);
        boolean ok = true;
        if (toResident) {
            if (!AccountValidator.isValidYearLevel(chosenYear)) {
                yearTil.setError(getString(R.string.admin_error_year));
                ok = false;
            }
            if (chosenSupervisorId == 0) {
                supervisorTil.setError(getString(attendings.isEmpty()
                        ? R.string.admin_error_no_attendings : R.string.admin_error_supervisor));
                ok = false;
            }
        }

        // 2. An attending who still supervises residents cannot be moved to another role.
        int assigned = residentsAssignedTo(user.getId());
        if (user.isAttending() && !User.ROLE_ATTENDING.equals(chosenRole) && assigned > 0) {
            roleTil.setError(getString(R.string.admin_edit_error_has_residents_fmt, assigned));
            ok = false;
        }
        if (!ok) return;

        // 3. Save onto a fresh copy so the active flag set below is not overwritten.
        User u = users.getUser(user.getId());
        u.setRole(chosenRole);
        if (toResident) {
            u.setYearLevel(chosenYear);
            u.setAttendingId(chosenSupervisorId);
        } else {
            u.setYearLevel(0);
            u.setAttendingId(0);
            u.setRotation("");
        }
        users.updateUser(u);
        Toast.makeText(this, getString(R.string.admin_edit_saved_fmt, AttUi.nameOf(u)), Toast.LENGTH_SHORT).show();
        finish();
    }

    private int residentsAssignedTo(long attendingId) {
        int n = 0;
        for (User u : users.getAllUsers()) if (u.isResident() && u.getAttendingId() == attendingId) n++;
        return n;
    }

    // ---- account status -----------------------------------------------------------------

    private void bindStatus() {
        ((TextView) findViewById(R.id.statusTv)).setText(user.isActive()
                ? R.string.admin_edit_status_active : R.string.admin_edit_status_inactive);
        toggleActiveBtn.setText(user.isActive() ? R.string.admin_edit_deactivate : R.string.admin_edit_reactivate);
        int color = getColor(user.isActive() ? R.color.mv_accent : R.color.mv_primary);
        toggleActiveBtn.setTextColor(color);
        toggleActiveBtn.setStrokeColor(android.content.res.ColorStateList.valueOf(color));
        // The admin cannot lock themselves out.
        toggleActiveBtn.setEnabled(!isSelf);
        findViewById(R.id.selfNoteTv).setVisibility(isSelf ? View.VISIBLE : View.GONE);

        TextView inactive = findViewById(R.id.userInactiveTv);
        inactive.setVisibility(user.isActive() ? View.GONE : View.VISIBLE);
    }

    private void confirmToggleActive() {
        boolean deactivating = user.isActive();
        String name = AttUi.nameOf(user);
        String message = getString(deactivating ? R.string.admin_edit_deactivate_message_fmt
                : R.string.admin_edit_reactivate_message_fmt, name);
        int assigned = residentsAssignedTo(user.getId());
        if (deactivating && user.isAttending() && assigned > 0) {
            message += "\n\n" + getString(R.string.admin_edit_deactivate_residents_fmt, assigned);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(deactivating ? R.string.admin_edit_deactivate_title : R.string.admin_edit_reactivate_title)
                .setMessage(message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(deactivating ? R.string.admin_edit_deactivate : R.string.admin_edit_reactivate, (d, w) -> {
                    users.setActive(user.getId(), !deactivating);
                    user.setActive(!deactivating);
                    bindStatus();
                    Toast.makeText(this, getString(deactivating ? R.string.admin_edit_deactivated_toast_fmt
                            : R.string.admin_edit_reactivated_toast_fmt, name), Toast.LENGTH_SHORT).show();
                })
                .show();
    }
}
