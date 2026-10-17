package com.itismob.s01.dumpit.theodore.mco2.ui.search;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Attending – Resident Search & Filter + Results (owner: Sanson).
 * TODO(Sanson): surname, first name, year level, medical school → name, year level, attending in charge, medical school.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class ResidentSearchActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Attending – Resident Search & Filter + Results", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Attending – Resident Search & Filter + Results", "Sanson"));
    }
}
