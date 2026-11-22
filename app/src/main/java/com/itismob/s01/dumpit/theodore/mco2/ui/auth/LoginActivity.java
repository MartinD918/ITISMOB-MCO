package com.itismob.s01.dumpit.theodore.mco2.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.itismob.s01.dumpit.theodore.mco2.MainActivity;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.SampleData;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.FirestoreDataRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Log-In (owner: Chiuten). Checks credentials with Firebase Authentication and loads the
 * role profile from Cloud Firestore before routing to the role-based home screen.
 * Skipped automatically if a session is already remembered.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout emailTil, passwordTil;
    private TextInputEditText emailEt, passwordEt;
    private SessionManager session;
    private FirebaseAuth auth;
    private MaterialButton loginBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
        auth = FirebaseAuth.getInstance();

        // 1. Keep a remembered session only while Firebase still has the signed-in account.
        if (session.isLoggedIn() && auth.getCurrentUser() != null) {
            openHome();
            return;
        }
        if (session.isLoggedIn()) session.logout();

        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_login);
        UiUtils.applySystemBarInsets(findViewById(R.id.main));
        emailTil = findViewById(R.id.emailTil);
        passwordTil = findViewById(R.id.passwordTil);
        emailEt = findViewById(R.id.emailEt);
        passwordEt = findViewById(R.id.passwordEt);
        loginBtn = findViewById(R.id.loginBtn);

        // 2. Pre-fill the last email used on this phone.
        emailEt.setText(session.getLastEmail());

        loginBtn.setOnClickListener(v -> attemptLogin());
        passwordEt.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        // 3. Prototype demo chips fill a sample account.
        Chip resident = findViewById(R.id.demoResidentChip);
        Chip attending = findViewById(R.id.demoAttendingChip);
        Chip admin = findViewById(R.id.demoAdminChip);
        resident.setOnClickListener(v -> fillDemo("elara.deguzman@pgh.ph"));
        attending.setOnClickListener(v -> fillDemo("roberto.cruz@pgh.ph"));
        admin.setOnClickListener(v -> fillDemo("admin@pgh.ph"));
    }

    private void fillDemo(String email) {
        emailEt.setText(email);
        passwordEt.setText(SampleData.DEMO_PASSWORD);
        emailTil.setError(null);
        passwordTil.setError(null);
    }

    private void attemptLogin() {
        String email = emailEt.getText() == null ? "" : emailEt.getText().toString().trim();
        String password = passwordEt.getText() == null ? "" : passwordEt.getText().toString();

        // 1. Required fields.
        emailTil.setError(email.isEmpty() ? getString(R.string.login_error_email) : null);
        passwordTil.setError(password.isEmpty() ? getString(R.string.login_error_password) : null);
        if (email.isEmpty() || password.isEmpty()) return;

        // 2. Verify the password with Firebase Authentication.
        loginBtn.setEnabled(false);
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) {
                loginBtn.setEnabled(true);
                int error = task.getException() instanceof FirebaseNetworkException
                        ? R.string.login_error_network : R.string.login_error_invalid;
                passwordTil.setError(getString(error));
                return;
            }

            // 3. Load the trusted role/profile assigned in Firestore for this Auth UID.
            FirebaseUser firebaseUser = auth.getCurrentUser();
            if (firebaseUser == null) {
                loginBtn.setEnabled(true);
                auth.signOut();
                passwordTil.setError(getString(R.string.login_error_invalid));
                return;
            }
            new FirestoreDataRepository(this).loadProfile(firebaseUser.getUid(), email, (user, error) -> {
                loginBtn.setEnabled(true);
                if (user == null) {
                    auth.signOut();
                    Toast.makeText(this, error == null ? "Firestore user profile is unavailable." : error,
                            Toast.LENGTH_LONG).show();
                    return;
                }
                // 4. Remember the profile and open the matching view.
                session.login(user);
                Toast.makeText(this, getString(R.string.login_welcome_fmt, user.getDisplayName()), Toast.LENGTH_SHORT).show();
                openHome();
            });
        });
    }

    private void openHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
