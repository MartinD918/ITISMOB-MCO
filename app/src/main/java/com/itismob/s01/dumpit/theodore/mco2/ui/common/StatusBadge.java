package com.itismob.s01.dumpit.theodore.mco2.ui.common;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

/** Colours a pill TextView (style MedVault.Badge) for a case status or complexity. */
public final class StatusBadge {

    private StatusBadge() { }

    public static void applyStatus(TextView badge, String status) {
        int text, bg, label;
        if (PatientCase.STATUS_APPROVED.equals(status)) {
            text = R.color.status_approved; bg = R.color.status_approved_bg; label = R.string.status_approved;
        } else if (PatientCase.STATUS_FLAGGED.equals(status)) {
            text = R.color.status_flagged; bg = R.color.status_flagged_bg; label = R.string.status_flagged;
        } else {
            text = R.color.status_pending; bg = R.color.status_pending_bg; label = R.string.status_pending;
        }
        paint(badge, label, text, bg);
    }

    /** Hidden when the case has not been tagged yet. */
    public static void applyComplexity(TextView badge, String complexity) {
        if (complexity == null || complexity.isEmpty()) {
            badge.setVisibility(android.view.View.GONE);
            return;
        }
        badge.setVisibility(android.view.View.VISIBLE);
        boolean complex = PatientCase.COMPLEXITY_COMPLEX.equals(complexity);
        paint(badge, complex ? R.string.complexity_complex : R.string.complexity_routine,
                complex ? R.color.mv_on_secondary_container : R.color.mv_on_primary_container,
                complex ? R.color.mv_secondary_container : R.color.mv_primary_container);
    }

    /** Text for a status, e.g. "Approved", for places that are not a badge. */
    public static int statusLabel(String status) {
        if (PatientCase.STATUS_APPROVED.equals(status)) return R.string.status_approved;
        if (PatientCase.STATUS_FLAGGED.equals(status)) return R.string.status_flagged;
        return R.string.status_pending;
    }

    private static void paint(TextView badge, int label, int textColor, int bgColor) {
        badge.setText(label);
        badge.setTextColor(ContextCompat.getColor(badge.getContext(), textColor));
        badge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(badge.getContext(), bgColor)));
    }
}
