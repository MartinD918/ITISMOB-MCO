package com.itismob.s01.dumpit.theodore.mco2.ui.cases;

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
 * My Cases / List of Patient Case Log (owner: Dumpit).
 * TODO(Dumpit): procedure, date of surgery, role in surgery, review status, date approved, attending who reviewed.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class CaseListFragment extends Fragment {

    public static final String ARG_RESIDENT_ID = "residentId";

    public static CaseListFragment newInstance(long residentId) {
        CaseListFragment f = new CaseListFragment();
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
        tv.setText(getString(R.string.placeholder_fmt, "My Cases / List of Patient Case Log", "Dumpit"));
        return view;
    }
}
