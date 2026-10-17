package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.User;

/** Holds one row of item_resident.xml. */
public class ResidentViewHolder extends RecyclerView.ViewHolder {

    private final View avatar;
    private final TextView nameTv, yearRotationTv, caseCountTv, waitingTv;

    public ResidentViewHolder(@NonNull View itemView) {
        super(itemView);
        avatar = itemView.findViewById(R.id.residentAvatar);
        nameTv = itemView.findViewById(R.id.nameTv);
        yearRotationTv = itemView.findViewById(R.id.yearRotationTv);
        caseCountTv = itemView.findViewById(R.id.caseCountTv);
        waitingTv = itemView.findViewById(R.id.waitingTv);
    }

    public void bindData(ResidentAdapter.Item item) {
        Context ctx = itemView.getContext();
        User r = item.getResident();
        AttUi.bindAvatar(avatar, r);
        nameTv.setText(r.getDisplayName());
        String rotation = r.getRotation();
        yearRotationTv.setText(rotation == null || rotation.isEmpty()
                ? ctx.getString(R.string.att_resident_year_only_fmt, r.getYearLevel())
                : ctx.getString(R.string.att_resident_year_rotation_fmt, r.getYearLevel(), rotation));
        caseCountTv.setText(ctx.getResources().getQuantityString(R.plurals.att_resident_cases_fmt,
                item.getCaseCount(), item.getCaseCount()));
        // Cases waiting for review are the thing an attending acts on, so they get the loud colour.
        if (item.getPendingCount() > 0) {
            AttUi.paintWarn(waitingTv, ctx.getResources().getQuantityString(R.plurals.att_resident_waiting_fmt,
                    item.getPendingCount(), item.getPendingCount()));
        } else {
            AttUi.paintGood(waitingTv, ctx.getString(R.string.att_resident_all_reviewed));
        }
    }
}
