package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;

/**
 * Resident Dashboard + Case History (attending view) (owner: Navato).
 * TODO(Navato): resident's dashboard and case history.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class ResidentDetailActivity extends AppCompatActivity {

    public static final String EXTRA_RESIDENT_ID = "resident_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_placeholder);
        UiUtils.setupScreen(this, "Resident Dashboard + Case History", true);
        TextView tv = findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Resident Dashboard + Case History (attending view)", "Navato"));
    }
}
