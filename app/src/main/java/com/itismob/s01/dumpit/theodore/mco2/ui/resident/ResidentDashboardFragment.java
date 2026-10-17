package com.itismob.s01.dumpit.theodore.mco2.ui.resident;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.itismob.s01.dumpit.theodore.mco2.R;

/**
 * Resident Dashboard (owner: Dumpit).
 * TODO(Dumpit): total case count, stats by procedure / role / complexity, month-by-month trend, progress bars vs minimum requirements, countdown to next evaluation, pending reviews list, for-revision list.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class ResidentDashboardFragment extends Fragment {

    public static final String ARG_RESIDENT_ID = "residentId";

    public static ResidentDashboardFragment newInstance(long residentId) {
        ResidentDashboardFragment f = new ResidentDashboardFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_RESIDENT_ID, residentId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_placeholder, container, false);
        TextView tv = view.findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Resident Dashboard", "Dumpit"));
        return view;
    }
}
