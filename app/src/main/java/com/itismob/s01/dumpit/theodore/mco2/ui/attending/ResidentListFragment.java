package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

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
 * Attending – Resident List (owner: Navato).
 * TODO(Navato): residents assigned to me, case count, no. of cases waiting for review, shortcut to ResidentDetailActivity.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class ResidentListFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_placeholder, container, false);
        TextView tv = view.findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Attending – Resident List", "Navato"));
        return view;
    }
}
