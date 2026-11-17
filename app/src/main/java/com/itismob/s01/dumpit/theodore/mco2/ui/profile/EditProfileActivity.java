package com.itismob.s01.dumpit.theodore.mco2.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.ReferenceRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.PasswordHasher;
import com.itismob.s01.dumpit.theodore.mco2.util.AccountValidator;

import java.util.ArrayList;
import java.util.List;

/**
 * Edit Profile (owner: Navato). The logged-in user edits their own details: name, profile
 * picture, rotation (residents), sub-specialty / experience / affiliations / fellowship
 * (attendings), medical school, residency, certifications, and password.
 * Year level is read-only because the admin manages it.
 */
public class EditProfileActivity extends AppCompatActivity {

    private UserRepository users;
    private ReferenceRepository reference;
    private User user;

    private TextInputLayout firstNameTil, lastNameTil, schoolOtherTil, currentPwTil, newPwTil, confirmPwTil;
    private TextInputEditText firstNameEt, lastNameEt, subSpecialtyEt, experienceEt, hospitalsEt, fellowshipEt,
            schoolOtherEt, residencyEt, currentPwEt, newPwEt, confirmPwEt;
    private MaterialAutoCompleteTextView rotationAc, schoolAc;
    private ChipGroup certCg;
    private View certEmptyTv;

    private final List<String> certifications = new ArrayList<>();
    private String photoUri = "";

    /** Photo picker; the chosen picture is only saved when the user taps Save. */
    private final androidx.activity.result.ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_edit_profile);
        UiUtils.setupScreen(this, getString(R.string.profile_edit_title), true);

        // 1. Who is editing? Always the logged-in user.
        users = new UserRepository(this);
        reference = new ReferenceRepository(this);
        user = users.getUser(new SessionManager(this).getUserId());
        if (user == null) {
            Toast.makeText(this, R.string.profile_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        findFields();
        fillFields();
        findViewById(R.id.cancelBtn).setOnClickListener(v -> finish());
        findViewById(R.id.saveBtn).setOnClickListener(v -> save());
    }

    private void findFields() {
        firstNameTil = findViewById(R.id.firstNameTil);
        lastNameTil = findViewById(R.id.lastNameTil);
        schoolOtherTil = findViewById(R.id.schoolOtherTil);
        currentPwTil = findViewById(R.id.currentPwTil);
        newPwTil = findViewById(R.id.newPwTil);
        confirmPwTil = findViewById(R.id.confirmPwTil);
        firstNameEt = findViewById(R.id.firstNameEt);
        lastNameEt = findViewById(R.id.lastNameEt);
        subSpecialtyEt = findViewById(R.id.subSpecialtyEt);
        experienceEt = findViewById(R.id.experienceEt);
        hospitalsEt = findViewById(R.id.hospitalsEt);
        fellowshipEt = findViewById(R.id.fellowshipEt);
        schoolOtherEt = findViewById(R.id.schoolOtherEt);
        residencyEt = findViewById(R.id.residencyEt);
        currentPwEt = findViewById(R.id.currentPwEt);
        newPwEt = findViewById(R.id.newPwEt);
        confirmPwEt = findViewById(R.id.confirmPwEt);
        rotationAc = findViewById(R.id.rotationAc);
        schoolAc = findViewById(R.id.schoolAc);
        certCg = findViewById(R.id.certCg);
        certEmptyTv = findViewById(R.id.certEmptyTv);
    }

    private void fillFields() {
        // 1. Shared fields.
        firstNameEt.setText(user.getFirstName());
        lastNameEt.setText(user.getLastName());
        ((TextInputEditText) findViewById(R.id.emailEt)).setText(user.getEmail());
        photoUri = user.getPhotoUri() == null ? "" : user.getPhotoUri();
        refreshAvatar();
        findViewById(R.id.changePhotoBtn).setOnClickListener(v -> pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        findViewById(R.id.removePhotoBtn).setOnClickListener(v -> {
            photoUri = "";
            refreshAvatar();
        });

        // 2. Admins only have a name, a picture and a password; hide the clinical sections.
        findViewById(R.id.professionalGroup).setVisibility(user.isAdmin() ? View.GONE : View.VISIBLE);
        if (user.isAdmin()) return;

        // 3. Role-specific groups.
        findViewById(R.id.residentGroup).setVisibility(user.isResident() ? View.VISIBLE : View.GONE);
        findViewById(R.id.attendingGroup).setVisibility(user.isAttending() ? View.VISIBLE : View.GONE);
        if (user.isResident()) {
            ((TextInputEditText) findViewById(R.id.yearEt)).setText(getString(R.string.year_level_fmt, user.getYearLevel()));
            UiUtils.setDropdown(rotationAc, reference.getRotations());
            rotationAc.setText(user.getRotation(), false);
        } else {
            subSpecialtyEt.setText(user.getSubSpecialty());
            experienceEt.setText(String.valueOf(user.getYearsExperience()));
            hospitalsEt.setText(user.getHospitalAffiliations());
            fellowshipEt.setText(user.getFellowshipTraining());
        }

        // 4. Medical school: a list plus "Others" with a free-text box.
        List<String> schools = reference.withOthers(reference.getMedicalSchools());
        UiUtils.setDropdown(schoolAc, schools);
        String current = user.getMedicalSchool() == null ? "" : user.getMedicalSchool();
        if (schools.contains(current) && !current.isEmpty()) {
            schoolAc.setText(current, false);
        } else if (!current.isEmpty()) {
            schoolAc.setText(ReferenceRepository.OTHERS, false);
            schoolOtherEt.setText(current);
            schoolOtherTil.setVisibility(View.VISIBLE);
        }
        schoolAc.setOnItemClickListener((parent, v, position, id) -> {
            boolean others = ReferenceRepository.OTHERS.equals(schools.get(position));
            schoolOtherTil.setVisibility(others ? View.VISIBLE : View.GONE);
            schoolOtherTil.setError(null);
        });
        residencyEt.setText(user.getResidencyTraining());

        // 5. Certifications.
        for (String cert : user.getCertifications()) if (!cert.trim().isEmpty()) certifications.add(cert.trim());
        renderCertifications();
        findViewById(R.id.addCertBtn).setOnClickListener(v -> showAddCertificationDialog());
    }

    // ---- photo --------------------------------------------------------------------------

    private void onPhotoPicked(Uri uri) {
        if (uri == null) return;                    // picker closed without a choice
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException | UnsupportedOperationException e) {
            // Some pickers only grant temporary access; the picture still shows for this session.
        }
        photoUri = uri.toString();
        refreshAvatar();
    }

    private void refreshAvatar() {
        AttUi.previewPhoto(findViewById(R.id.editAvatar), user, photoUri);
        // "Remove photo" only makes sense when there is a photo.
        findViewById(R.id.removePhotoBtn).setVisibility(photoUri.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ---- certifications -----------------------------------------------------------------

    private void renderCertifications() {
        certCg.removeAllViews();
        for (String cert : certifications) {
            Chip chip = (Chip) LayoutInflater.from(this).inflate(R.layout.item_att_cert_chip, certCg, false);
            chip.setText(cert);
            chip.setCloseIconVisible(true);
            chip.setCloseIconContentDescription(getString(R.string.profile_edit_cert_remove_desc));
            chip.setOnCloseIconClickListener(v -> {
                certifications.remove(cert);
                renderCertifications();
            });
            certCg.addView(chip);
        }
        certEmptyTv.setVisibility(certifications.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showAddCertificationDialog() {
        View body = getLayoutInflater().inflate(R.layout.dialog_att_add_cert, null);
        TextInputEditText certEt = body.findViewById(R.id.certEt);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_edit_cert_dialog_title)
                .setView(body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.profile_edit_cert_add_confirm, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String text = certEt.getText() == null ? "" : certEt.getText().toString().trim();
                    if (text.isEmpty()) {
                        ((TextInputLayout) body.findViewById(R.id.certTil)).setError(getString(R.string.profile_edit_cert_hint));
                        return;
                    }
                    if (!certifications.contains(text)) certifications.add(text);
                    renderCertifications();
                    dialog.dismiss();
                }));
        dialog.show();
    }

    // ---- save ---------------------------------------------------------------------------

    private void save() {
        // 1. Required fields.
        String first = text(firstNameEt);
        String last = text(lastNameEt);
        firstNameTil.setError(first.isEmpty() ? getString(R.string.profile_edit_error_first) : null);
        lastNameTil.setError(last.isEmpty() ? getString(R.string.profile_edit_error_last) : null);
        boolean ok = !first.isEmpty() && !last.isEmpty();

        // 2. Medical school: "Others" needs a name.
        String school = text(schoolAc);
        if (ReferenceRepository.OTHERS.equals(school)) {
            school = text(schoolOtherEt);
            schoolOtherTil.setError(school.isEmpty() ? getString(R.string.profile_edit_error_school) : null);
            ok &= !school.isEmpty();
        }

        // 3. Password change is optional; if started, all three must be right.
        String newPassword = null;
        String current = currentPwEt.getText() == null ? "" : currentPwEt.getText().toString();
        String next = newPwEt.getText() == null ? "" : newPwEt.getText().toString();
        String confirm = confirmPwEt.getText() == null ? "" : confirmPwEt.getText().toString();
        currentPwTil.setError(null);
        newPwTil.setError(null);
        confirmPwTil.setError(null);
        if (!current.isEmpty() || !next.isEmpty() || !confirm.isEmpty()) {
            if (current.isEmpty()) {
                currentPwTil.setError(getString(R.string.profile_edit_error_password_required));
                ok = false;
            } else if (!PasswordHasher.verify(current, user.getPassword())) {
                currentPwTil.setError(getString(R.string.profile_edit_error_password_current));
                ok = false;
            }
            if (!AccountValidator.isValidPassword(next)) {
                newPwTil.setError(getString(R.string.profile_edit_error_password_new));
                ok = false;
            } else if (!AccountValidator.passwordsMatch(next, confirm)) {
                confirmPwTil.setError(getString(R.string.profile_edit_error_password_match));
                ok = false;
            }
            if (ok) newPassword = next;
        }
        if (!ok) return;

        // 4. Apply to a fresh copy of the account and save it.
        User u = users.getUser(user.getId());
        u.setFirstName(first);
        u.setLastName(last);
        u.setPhotoUri(photoUri);
        if (!u.isAdmin()) {
            u.setMedicalSchool(school);
            u.setResidencyTraining(text(residencyEt));
            u.setCertifications(new ArrayList<>(certifications));
            if (u.isResident()) {
                u.setRotation(text(rotationAc));
            } else {
                u.setSubSpecialty(text(subSpecialtyEt));
                String years = text(experienceEt);
                u.setYearsExperience(years.isEmpty() ? 0 : Integer.parseInt(years));
                u.setHospitalAffiliations(text(hospitalsEt));
                u.setFellowshipTraining(text(fellowshipEt));
            }
        }
        if (newPassword != null) u.setPassword(newPassword);
        users.updateUser(u);
        Toast.makeText(this, R.string.profile_edit_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private static String text(android.widget.TextView view) {
        return view.getText() == null ? "" : view.getText().toString().trim();
    }
}
