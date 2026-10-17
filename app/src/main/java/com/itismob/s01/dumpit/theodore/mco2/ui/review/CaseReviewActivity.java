package com.itismob.s01.dumpit.theodore.mco2.ui.review;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Attending Review (owner: Chiuten).
 * TODO(Chiuten): resident's case log, complexity dropdown, status dropdown (approve / revise), comments.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class CaseReviewActivity extends AppCompatActivity {

    public static final String EXTRA_CASE_NUMBER = "case_number";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Attending Review", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Attending Review", "Chiuten"));
    }
}
