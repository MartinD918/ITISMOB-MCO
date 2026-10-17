package com.itismob.s01.dumpit.theodore.mco2.ui.admin;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Admin – Add Account (was Registration) (owner: Chiuten).
 * TODO(Chiuten): admin creates an account and assigns role.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class AddAccountActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Admin – Add Account", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Admin – Add Account (was Registration)", "Chiuten"));
    }
}
