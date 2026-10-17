package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.cases.CaseListFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.ui.resident.ResidentDashboardFragment;

/**
 * Resident Dashboard + Case History, attending/admin view (owner: Navato). The title is the
 * resident's name; two tabs host the resident's dashboard and their case history.
 */
public class ResidentDetailActivity extends AppCompatActivity {

    public static final String EXTRA_RESIDENT_ID = "resident_id";

    private long residentId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_resident_detail);

        // 1. Which resident? (Bad id → close.)
        residentId = getIntent().getLongExtra(EXTRA_RESIDENT_ID, 0);
        User resident = new UserRepository(this).getUser(residentId);
        if (resident == null) {
            UiUtils.setupScreen(this, getString(R.string.att_detail_tab_dashboard), true);
            Toast.makeText(this, R.string.att_detail_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // 2. Title = name, subtitle = year level and rotation.
        UiUtils.setupScreen(this, resident.getDisplayName(), true);
        if (getSupportActionBar() != null) {
            String rotation = resident.getRotation() == null ? "" : resident.getRotation();
            getSupportActionBar().setSubtitle(rotation.isEmpty()
                    ? getString(R.string.att_resident_year_only_fmt, resident.getYearLevel())
                    : getString(R.string.att_detail_subtitle_fmt, resident.getYearLevel(), rotation));
        }

        // 3. Tabs: Dashboard | Case History.
        ViewPager2 pager = findViewById(R.id.detailPager);
        pager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return position == 0 ? ResidentDashboardFragment.newInstance(residentId)
                        : CaseListFragment.newInstance(residentId);
            }

            @Override
            public int getItemCount() { return 2; }
        });
        TabLayout tabs = findViewById(R.id.detailTabs);
        new TabLayoutMediator(tabs, pager, (tab, position) -> tab.setText(position == 0
                ? R.string.att_detail_tab_dashboard : R.string.att_detail_tab_history)).attach();
    }
}
