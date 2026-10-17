package com.itismob.s01.dumpit.theodore.mco2.ui.cases;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Patient Case Log – New / Edit (owner: Estrella).
 * TODO(Estrella): new log, edit option (pending/flagged only), dropdowns with Others, ownership lock.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class CaseFormActivity extends AppCompatActivity {

    public static final String EXTRA_CASE_NUMBER = "case_number";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Patient Case Log – New / Edit", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Patient Case Log – New / Edit", "Estrella"));
    }
}
