package com.itismob.s01.dumpit.theodore.mco2.ui.admin;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Admin – Edit User (owner: (unassigned)).
 * TODO((unassigned)): reassign role, update year level, assign attending, deactivate.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class EditUserActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "user_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Admin – Edit User", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Admin – Edit User", "(unassigned)"));
    }
}
