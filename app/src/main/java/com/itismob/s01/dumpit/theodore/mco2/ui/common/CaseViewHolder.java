package com.itismob.s01.dumpit.theodore.mco2.ui.common;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;

import java.util.Map;

/** Holds one row of item_case.xml. */
public class CaseViewHolder extends RecyclerView.ViewHolder {

    private final TextView caseNumberTv, statusTv, procedureTv, dateRoleTv, residentTv, reviewTv, complexityTv;

    public CaseViewHolder(@NonNull View itemView) {
        super(itemView);
        caseNumberTv = itemView.findViewById(R.id.caseNumberTv);
        statusTv = itemView.findViewById(R.id.statusTv);
        procedureTv = itemView.findViewById(R.id.procedureTv);
        dateRoleTv = itemView.findViewById(R.id.dateRoleTv);
        residentTv = itemView.findViewById(R.id.residentTv);
        reviewTv = itemView.findViewById(R.id.reviewTv);
        complexityTv = itemView.findViewById(R.id.complexityTv);
    }

    public void bindData(PatientCase c, Map<Long, String> names, boolean showResident) {
        android.content.Context ctx = itemView.getContext();
        caseNumberTv.setText(ctx.getString(R.string.case_number_fmt, c.getCaseNumber()));
        procedureTv.setText(c.getProcedure());
        dateRoleTv.setText(ctx.getString(R.string.case_date_role_fmt,
                DateUtils.display(c.getProcedureDate()), c.getResidentRole()));
        StatusBadge.applyStatus(statusTv, c.getStatus());
        StatusBadge.applyComplexity(complexityTv, c.getComplexity());

        if (showResident) {
            residentTv.setVisibility(View.VISIBLE);
            residentTv.setText(ctx.getString(R.string.case_resident_fmt, nameOf(names, c.getResidentId())));
        } else {
            residentTv.setVisibility(View.GONE);
        }

        if (c.getReviewerId() != 0 && !c.isPending()) {
            reviewTv.setVisibility(View.VISIBLE);
            reviewTv.setText(ctx.getString(c.isApproved() ? R.string.case_approved_by_fmt : R.string.case_flagged_by_fmt,
                    DateUtils.display(c.getDateReviewed()), nameOf(names, c.getReviewerId())));
        } else {
            reviewTv.setVisibility(View.GONE);
        }
    }

    private static String nameOf(Map<Long, String> names, long id) {
        String n = names == null ? null : names.get(id);
        return n == null ? "—" : n;
    }
}
