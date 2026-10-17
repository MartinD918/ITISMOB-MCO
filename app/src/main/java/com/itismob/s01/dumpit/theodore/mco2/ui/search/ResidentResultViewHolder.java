package com.itismob.s01.dumpit.theodore.mco2.ui.search;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.Locale;

/** One row of item_resident_result.xml: name, year level, medical school, attending in charge. */
public class ResidentResultViewHolder extends RecyclerView.ViewHolder {

    private final TextView initialsTv, nameTv, yoursTv, yearSchoolTv, attendingTv;

    public ResidentResultViewHolder(@NonNull View itemView) {
        super(itemView);
        initialsTv = itemView.findViewById(R.id.initialsTv);
        nameTv = itemView.findViewById(R.id.nameTv);
        yoursTv = itemView.findViewById(R.id.yoursTv);
        yearSchoolTv = itemView.findViewById(R.id.yearSchoolTv);
        attendingTv = itemView.findViewById(R.id.attendingTv);
    }

    public void bindData(User r, String attendingName, boolean isMine, String surnameQuery, String firstNameQuery) {
        android.content.Context ctx = itemView.getContext();

        // 1. Avatar initials and "Surname, First" with the typed letters in bold.
        initialsTv.setText(initial(r.getFirstName()) + initial(r.getLastName()));
        SpannableStringBuilder name = new SpannableStringBuilder();
        appendHighlighted(name, r.getLastName(), surnameQuery);
        name.append(", ");
        appendHighlighted(name, r.getFirstName(), firstNameQuery);
        nameTv.setText(name);

        // 2. Year level · medical school, attending in charge.
        String school = r.getMedicalSchool().isEmpty() ? "—" : r.getMedicalSchool();
        yearSchoolTv.setText(ctx.getString(R.string.rsearch_year_school_fmt, r.getYearLevel(), school));
        attendingTv.setText(ctx.getString(R.string.rsearch_attending_fmt,
                attendingName == null ? ctx.getString(R.string.rsearch_unassigned) : attendingName));
        yoursTv.setVisibility(isMine ? View.VISIBLE : View.GONE);
    }

    private static String initial(String s) {
        return s == null || s.isEmpty() ? "" : s.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    /** Appends {@code text}, making the first case-insensitive match of {@code query} bold and green. */
    private void appendHighlighted(SpannableStringBuilder sb, String text, String query) {
        int highlightColor = ContextCompat.getColor(itemView.getContext(), R.color.mv_primary);
        int start = sb.length();
        sb.append(text);
        if (query == null || query.isEmpty()) return;
        int at = text.toLowerCase(Locale.ROOT).indexOf(query.toLowerCase(Locale.ROOT));
        if (at >= 0) {
            int end = start + at + query.length();
            sb.setSpan(new StyleSpan(Typeface.BOLD), start + at, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new ForegroundColorSpan(highlightColor), start + at, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }
}
