package com.itismob.s01.dumpit.theodore.mco2.ui.profile;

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
 * Profile (owner: Navato).
 * TODO(Navato): full name, picture, specialty, sub-specialty (attendings), email, year level (residents), years experience / hospital affiliations / fellowship (attendings), current rotation (residents), medical school, residency training, certifications (add/remove), edit profile, log out.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class ProfileFragment extends Fragment {

    public static final String ARG_USER_ID = "userId";

    public static ProfileFragment newInstance(long userId) {
        ProfileFragment f = new ProfileFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_USER_ID, userId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_placeholder, container, false);
        TextView tv = view.findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Profile", "Navato"));
        return view;
    }
}
