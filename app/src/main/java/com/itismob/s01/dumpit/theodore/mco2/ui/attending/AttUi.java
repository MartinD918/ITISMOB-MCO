package com.itismob.s01.dumpit.theodore.mco2.ui.attending;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.util.NameUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.WorkloadStats;

import java.io.InputStream;
import java.util.Locale;

/**
 * Small view helpers shared by the attending, review, profile and admin screens
 * (stat tiles, pills, avatars, empty states, detail rows, workload rows).
 */
public final class AttUi {

    private AttUi() { }

    public static int dp(Context context, int dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                context.getResources().getDisplayMetrics()));
    }

    /** "Dr. Elara De Guzman" for clinicians, plain "First Last" for the admin account. */
    public static String nameOf(User user) {
        return user.isAdmin() ? user.getFirstName() + " " + user.getLastName() : user.getDisplayName();
    }

    // ---- pills --------------------------------------------------------------------------

    /** Colours a MedVault.Badge pill. */
    public static void paintPill(TextView pill, CharSequence text, @ColorRes int textColor, @ColorRes int bgColor) {
        pill.setText(text);
        pill.setTextColor(ContextCompat.getColor(pill.getContext(), textColor));
        pill.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(pill.getContext(), bgColor)));
    }

    public static void paintGood(TextView pill, CharSequence text) {
        paintPill(pill, text, R.color.status_approved, R.color.status_approved_bg);
    }

    public static void paintWarn(TextView pill, CharSequence text) {
        paintPill(pill, text, R.color.status_pending, R.color.status_pending_bg);
    }

    public static void paintBad(TextView pill, CharSequence text) {
        paintPill(pill, text, R.color.status_flagged, R.color.status_flagged_bg);
    }

    public static void paintNeutral(TextView pill, CharSequence text) {
        paintPill(pill, text, R.color.mv_on_secondary_container, R.color.mv_secondary_container);
    }

    /** Role chip: residents green, attendings turquoise, admins red. */
    public static void paintRole(TextView pill, String role) {
        CharSequence label = NameUtils.roleLabel(role);
        if (User.ROLE_ATTENDING.equals(role)) paintNeutral(pill, label);
        else if (User.ROLE_ADMIN.equals(role)) paintBad(pill, label);
        else paintPill(pill, label, R.color.mv_on_primary_container, R.color.mv_primary_container);
    }

    // ---- tiles and empty states ---------------------------------------------------------

    /**
     * Fills an include of item_att_stat_tile.
     * @param tint colour of the icon (its round background is a light version of it)
     */
    public static void bindTile(View tile, @DrawableRes int icon, int value, @StringRes int label, @ColorRes int tint) {
        ImageView iconIv = tile.findViewById(R.id.statIconIv);
        iconIv.setImageResource(icon);
        int color = ContextCompat.getColor(tile.getContext(), tint);
        iconIv.setImageTintList(ColorStateList.valueOf(color));
        iconIv.setBackgroundTintList(ColorStateList.valueOf(withAlpha(color, 0.15f)));
        ((TextView) tile.findViewById(R.id.statValueTv)).setText(String.valueOf(value));
        ((TextView) tile.findViewById(R.id.statLabelTv)).setText(label);
    }

    /** Makes a tile tappable and shows a small chevron on it. */
    public static void makeTileClickable(View tile, View.OnClickListener listener) {
        tile.findViewById(R.id.statChevronIv).setVisibility(View.VISIBLE);
        tile.setOnClickListener(listener);
    }

    private static int withAlpha(int color, float alpha) {
        return (color & 0x00FFFFFF) | (Math.round(alpha * 255) << 24);
    }

    /** Fills an include of view_att_empty_state. */
    public static void bindEmpty(View empty, @DrawableRes int icon, @StringRes int title, @StringRes int message) {
        ((ImageView) empty.findViewById(R.id.emptyIconIv)).setImageResource(icon);
        ((TextView) empty.findViewById(R.id.emptyTitleTv)).setText(title);
        ((TextView) empty.findViewById(R.id.emptyMessageTv)).setText(message);
    }

    // ---- detail rows --------------------------------------------------------------------

    /** Adds a "label / value" line to a card; a blank value shows as an em dash. */
    public static void addField(ViewGroup parent, String label, String value) {
        View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_att_field_row, parent, false);
        ((TextView) row.findViewById(R.id.fieldLabelTv)).setText(label);
        ((TextView) row.findViewById(R.id.fieldValueTv)).setText(value == null || value.trim().isEmpty() ? "—" : value);
        parent.addView(row);
    }

    // ---- workload -----------------------------------------------------------------------

    /** Adds one resident's workload line (cases vs year-level average, plus a verdict pill). */
    public static void addWorkloadRow(ViewGroup parent, String name, WorkloadStats.Row row) {
        Context ctx = parent.getContext();
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_att_workload_row, parent, false);
        ((TextView) v.findViewById(R.id.workNameTv)).setText(name);
        TextView detail = v.findViewById(R.id.workDetailTv);
        TextView pill = v.findViewById(R.id.workPillTv);
        if (row.getPeerCount() > 1) {
            detail.setText(ctx.getString(R.string.att_workload_detail_fmt, row.getYearLevel(), row.getCases(),
                    String.format(Locale.US, "%.1f", row.getYearAverage())));
        } else {
            detail.setText(ctx.getString(R.string.att_workload_alone_fmt, row.getYearLevel(), row.getCases()));
        }
        switch (row.getLevel()) {
            case OVER:
                paintBad(pill, ctx.getString(R.string.att_workload_over));
                break;
            case UNDER:
                paintWarn(pill, ctx.getString(R.string.att_workload_under));
                break;
            default:
                if (row.getPeerCount() > 1) paintGood(pill, ctx.getString(R.string.att_workload_normal));
                else paintNeutral(pill, ctx.getString(R.string.att_workload_no_peers));
        }
        parent.addView(v);
    }

    // ---- avatar -------------------------------------------------------------------------

    /**
     * Fills an include of view_att_avatar: the user's photo if they have one and it can be read,
     * otherwise their initials.
     */
    public static void bindAvatar(View avatar, User user) {
        TextView initials = avatar.findViewById(R.id.avatarInitialsTv);
        ImageView photo = avatar.findViewById(R.id.avatarPhotoIv);
        initials.setText(NameUtils.initials(user.getFirstName(), user.getLastName()));
        int size = avatar.getLayoutParams() != null ? avatar.getLayoutParams().width : 0;
        if (size > 0) initials.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * 0.36f);
        Bitmap bmp = loadPhoto(avatar.getContext(), user.getPhotoUri());
        if (bmp != null) {
            photo.setImageBitmap(bmp);
            photo.setVisibility(View.VISIBLE);
        } else {
            photo.setImageDrawable(null);
            photo.setVisibility(View.GONE);
        }
    }

    /** Shows a freshly picked (not yet saved) photo in an avatar include. */
    public static void previewPhoto(View avatar, User user, String uri) {
        User copy = new User();
        copy.setFirstName(user.getFirstName());
        copy.setLastName(user.getLastName());
        copy.setPhotoUri(uri == null ? "" : uri);
        bindAvatar(avatar, copy);
    }

    /** A small (about 256 px) copy of the picture, or null if there is none or it cannot be opened. */
    public static Bitmap loadPhoto(Context context, String uriText) {
        if (uriText == null || uriText.isEmpty()) return null;
        ContentResolver resolver = context.getContentResolver();
        try {
            Uri uri = Uri.parse(uriText);
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = resolver.openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, bounds);
            }
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= 256 && bounds.outHeight / (sample * 2) >= 256) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            try (InputStream in = resolver.openInputStream(uri)) {
                return BitmapFactory.decodeStream(in, null, opts);
            }
        } catch (Exception e) {      // permission lost, file deleted, bad uri → fall back to initials
            return null;
        }
    }
}
