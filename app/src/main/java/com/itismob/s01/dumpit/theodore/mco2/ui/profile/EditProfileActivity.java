package com.itismob.s01.dumpit.theodore.mco2.ui.profile;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Edit Profile (owner: Navato).
 * TODO(Navato): edit profile fields, add/remove certifications.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class EditProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Edit Profile", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Edit Profile", "Navato"));
    }
}
