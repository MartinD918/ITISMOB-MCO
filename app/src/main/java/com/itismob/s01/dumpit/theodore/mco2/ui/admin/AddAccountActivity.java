package com.itismob.s01.dumpit.theodore.mco2.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.FirestoreDataRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.ReferenceRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.AccountValidator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Admin – Add Account (owner: Chiuten; this replaces "Registration" because only the admin
 * creates accounts). Name, email, temporary password and role, plus the details that go with
 * the role: year level, supervising attending and rotation for residents, sub-specialty for
 * attendings.
 */
public class AddAccountActivity extends AppCompatActivity {

    private UserRepository users;
    private ReferenceRepository reference;
    private List<User> attendings = new ArrayList<>();

    private TextInputLayout firstNameTil, lastNameTil, emailTil, passwordTil, roleTil, yearTil, supervisorTil;
    private TextInputEditText firstNameEt, lastNameEt, emailEt, passwordEt, subSpecialtyEt;
    private MaterialAutoCompleteTextView roleAc, yearAc, supervisorAc, rotationAc;
    private View residentGroup, attendingGroup;

    /** What the dropdowns currently hold, as stored values. */
    private String chosenRole = "";
    private int chosenYear = 0;
    private long chosenSupervisorId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_add_account);
        UiUtils.setupScreen(this, getString(R.string.admin_add_title), true);
        users = new UserRepository(this);
        reference = new ReferenceRepository(this);
        attendings = users.getAttendings();

        findFields();
        setUpDropdowns();
        findViewById(R.id.cancelBtn).setOnClickListener(v -> finish());
        findViewById(R.id.saveBtn).setOnClickListener(v -> save());
    }

    private void findFields() {
        firstNameTil = findViewById(R.id.firstNameTil);
        lastNameTil = findViewById(R.id.lastNameTil);
        emailTil = findViewById(R.id.emailTil);
        passwordTil = findViewById(R.id.passwordTil);
        roleTil = findViewById(R.id.roleTil);
        yearTil = findViewById(R.id.yearTil);
        supervisorTil = findViewById(R.id.supervisorTil);
        firstNameEt = findViewById(R.id.firstNameEt);
        lastNameEt = findViewById(R.id.lastNameEt);
        emailEt = findViewById(R.id.emailEt);
        passwordEt = findViewById(R.id.passwordEt);
        subSpecialtyEt = findViewById(R.id.subSpecialtyEt);
        roleAc = findViewById(R.id.roleAc);
        yearAc = findViewById(R.id.yearAc);
        supervisorAc = findViewById(R.id.supervisorAc);
        rotationAc = findViewById(R.id.rotationAc);
        residentGroup = findViewById(R.id.residentGroup);
        attendingGroup = findViewById(R.id.attendingGroup);
    }

    private void setUpDropdowns() {
        // 1. Role decides which extra card is shown.
        final List<String> roleRoles = Arrays.asList(User.ROLE_RESIDENT, User.ROLE_ATTENDING, User.ROLE_ADMIN);
        UiUtils.setDropdown(roleAc, Arrays.asList(getString(R.string.admin_role_resident),
                getString(R.string.admin_role_attending), getString(R.string.admin_role_admin)));
        roleAc.setOnItemClickListener((parent, v, position, id) -> {
            chosenRole = roleRoles.get(position);
            roleTil.setError(null);
            residentGroup.setVisibility(User.ROLE_RESIDENT.equals(chosenRole) ? View.VISIBLE : View.GONE);
            attendingGroup.setVisibility(User.ROLE_ATTENDING.equals(chosenRole) ? View.VISIBLE : View.GONE);
        });

        // 2. Resident details: year 1-4, supervising attending, rotation.
        UiUtils.setDropdown(yearAc, Arrays.asList(getString(R.string.year_level_fmt, 1), getString(R.string.year_level_fmt, 2),
                getString(R.string.year_level_fmt, 3), getString(R.string.year_level_fmt, 4)));
        yearAc.setOnItemClickListener((parent, v, position, id) -> {
            chosenYear = position + 1;
            yearTil.setError(null);
        });
        List<String> attendingNames = new ArrayList<>();
        for (User a : attendings) attendingNames.add(a.getDisplayName());
        UiUtils.setDropdown(supervisorAc, attendingNames);
        supervisorAc.setOnItemClickListener((parent, v, position, id) -> {
            chosenSupervisorId = attendings.get(position).getId();
            supervisorTil.setError(null);
        });
        UiUtils.setDropdown(rotationAc, reference.getRotations());
    }

    private void save() {
        // 1. Required text fields.
        String first = text(firstNameEt), last = text(lastNameEt);
        String email = text(emailEt);
        String password = passwordEt.getText() == null ? "" : passwordEt.getText().toString();
        firstNameTil.setError(first.isEmpty() ? getString(R.string.admin_error_first) : null);
        lastNameTil.setError(last.isEmpty() ? getString(R.string.admin_error_last) : null);
        boolean ok = !first.isEmpty() && !last.isEmpty();

        // 2. Email: present, well formed and not already used.
        if (email.isEmpty()) {
            emailTil.setError(getString(R.string.admin_error_email_required));
            ok = false;
        } else if (!AccountValidator.isValidEmail(email)) {
            emailTil.setError(getString(R.string.admin_error_email_format));
            ok = false;
        } else if (users.emailExists(email)) {
            emailTil.setError(getString(R.string.admin_error_email_taken));
            ok = false;
        } else {
            emailTil.setError(null);
        }

        // 3. Temporary password and role.
        passwordTil.setError(AccountValidator.isValidPassword(password) ? null : getString(R.string.admin_error_password));
        ok &= AccountValidator.isValidPassword(password);
        roleTil.setError(chosenRole.isEmpty() ? getString(R.string.admin_error_role) : null);
        ok &= !chosenRole.isEmpty();

        // 4. Role-specific details for a resident.
        if (User.ROLE_RESIDENT.equals(chosenRole)) {
            yearTil.setError(AccountValidator.isValidYearLevel(chosenYear) ? null : getString(R.string.admin_error_year));
            supervisorTil.setError(chosenSupervisorId != 0 ? null : getString(
                    attendings.isEmpty() ? R.string.admin_error_no_attendings : R.string.admin_error_supervisor));
            ok &= AccountValidator.isValidYearLevel(chosenYear) && chosenSupervisorId != 0;
        }
        if (!ok) return;

        // 5. Build the account and save it.
        User u = new User(0, email, password, chosenRole, first, last);
        u.setSpecialty("Obstetrics and Gynecology");
        if (User.ROLE_RESIDENT.equals(chosenRole)) {
            u.setYearLevel(chosenYear);
            u.setAttendingId(chosenSupervisorId);
            u.setRotation(text(rotationAc));
        } else if (User.ROLE_ATTENDING.equals(chosenRole)) {
            u.setSubSpecialty(text(subSpecialtyEt));
        }
        if (users.insertUser(u) < 0) {          // lost a race with another admin
            emailTil.setError(getString(R.string.admin_error_email_taken));
            return;
        }
        View saveBtn = findViewById(R.id.saveBtn);
        saveBtn.setEnabled(false);
        new FirestoreDataRepository(this).provisionUserAccount(u, password, (provisioned, error) -> {
            saveBtn.setEnabled(true);
            String msg = provisioned != null
                    ? getString(R.string.admin_add_saved_fmt, AttUi.nameOf(u))
                    : getString(R.string.admin_add_saved_fmt, AttUi.nameOf(u)) + " (Cloud sync failed: " + error + ")";
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private static String text(TextView view) {
        return view.getText() == null ? "" : view.getText().toString().trim();
    }
}
