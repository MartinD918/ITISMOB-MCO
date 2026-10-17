package com.itismob.s01.dumpit.theodore.mco2.ui.review;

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
 * Review Queue (pending cases of my residents) (owner: Chiuten).
 * TODO(Chiuten): pending cases of my residents, oldest first; tap → CaseReviewActivity.
 * PLACEHOLDER — replace this body with the real screen.
 */
public class ReviewQueueFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_placeholder, container, false);
        TextView tv = view.findViewById(R.id.placeholderTv);
        tv.setText(getString(R.string.placeholder_fmt, "Review Queue (pending cases of my residents)", "Chiuten"));
        return view;
    }
}
