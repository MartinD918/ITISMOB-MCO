package com.itismob.s01.dumpit.theodore.mco2.ui.export;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Export Case Summary (owner: Sanson).
 * TODO(Sanson): case counts by procedure, role per procedure, complexity per procedure; PDF + CSV.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class ExportSummaryActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Export Case Summary", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Export Case Summary", "Sanson"));
    }
}
