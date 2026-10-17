package com.itismob.s01.dumpit.theodore.mco2.ui.cases;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Case Details + Edit History (owner: Estrella).
 * TODO(Estrella): details, edit history, patient name only for the owner.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class CaseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_CASE_NUMBER = "case_number";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Case Details + Edit History", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Case Details + Edit History", "Estrella"));
    }
}
