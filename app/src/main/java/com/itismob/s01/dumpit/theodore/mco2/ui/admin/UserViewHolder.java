package com.itismob.s01.dumpit.theodore.mco2.ui.admin;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttUi;
import com.itismob.s01.dumpit.theodore.mco2.util.NameUtils;

/** Holds one row of item_user.xml. */
public class UserViewHolder extends RecyclerView.ViewHolder {

    private final View row, avatar;
    private final TextView nameTv, emailTv, roleTv, inactiveTv;

    public UserViewHolder(@NonNull View itemView) {
        super(itemView);
        row = itemView.findViewById(R.id.userRowLl);
        avatar = itemView.findViewById(R.id.userAvatar);
        nameTv = itemView.findViewById(R.id.userNameTv);
        emailTv = itemView.findViewById(R.id.userEmailTv);
        roleTv = itemView.findViewById(R.id.userRoleTv);
        inactiveTv = itemView.findViewById(R.id.userInactiveTv);
    }

    public void bindData(User u) {
        Context ctx = itemView.getContext();
        AttUi.bindAvatar(avatar, u);
        nameTv.setText(AttUi.nameOf(u));
        emailTv.setText(u.getEmail());
        AttUi.paintRole(roleTv, u.getRole());
        if (u.isResident()) {
            roleTv.setText(NameUtils.roleLabel(u.getRole()) + " · " + ctx.getString(R.string.admin_user_year_fmt, u.getYearLevel()));
        }
        // A deactivated account is greyed out and tagged.
        inactiveTv.setVisibility(u.isActive() ? View.GONE : View.VISIBLE);
        if (!u.isActive()) AttUi.paintBad(inactiveTv, ctx.getString(R.string.admin_users_deactivated));
        row.setAlpha(u.isActive() ? 1f : 0.65f);
    }
}
