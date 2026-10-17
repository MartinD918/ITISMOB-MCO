package com.itismob.s01.dumpit.theodore.mco2.ui.cases;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Case Search & Filter + Results (owner: Dumpit (resident filters), Estrella (attending filters), Navato (results)).
 * TODO(Dumpit (resident filters), Estrella (attending filters), Navato (results)): case number, diagnosis, procedure, date range, rotation, role, complexity, OB/GYN; attendings also resident, age bracket, status.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class CaseSearchActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Case Search & Filter + Results", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Case Search & Filter + Results", "Dumpit (resident filters), Estrella (attending filters), Navato (results)"));
    }
}
