package com.itismob.s01.dumpit.theodore.mco2.ui.export;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.util.Pair;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.data.CaseRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseSummary;
import com.itismob.s01.dumpit.theodore.mco2.util.CsvExporter;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;
import com.itismob.s01.dumpit.theodore.mco2.util.ExportRange;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Export Case Summary (owner: Sanson). Pick who the summary is for, a date range and which
 * cases count; the preview updates live (case counts by procedure, role per procedure,
 * complexity per procedure). Export writes a PDF or CSV and opens the share sheet
 * (email, Drive, Files…). Residents export their own log; attendings one or all of their
 * residents; the admin any resident or the whole department. No patient names are exported.
 */
public class ExportSummaryActivity extends AppCompatActivity {

    private static final String[][] PRESETS = {
            {ExportRange.THIS_MONTH, "export_preset_this_month"},
            {ExportRange.LAST_3_MONTHS, "export_preset_last_3"},
            {ExportRange.LAST_6_MONTHS, "export_preset_last_6"},
            {ExportRange.THIS_YEAR, "export_preset_this_year"},
            {ExportRange.ALL_TIME, "export_preset_all"},
    };
    private static final String CUSTOM = "custom";

    private User user;
    private CaseRepository caseRepo;
    private Map<Long, String> names;
    /** Residents in the "Summary for" dropdown; position 0 is "all". Empty for residents. */
    private final List<User> forResidents = new ArrayList<>();
    private int forPosition;

    private String fromIso = "", toIso = "";
    private String lastPresetKey = ExportRange.LAST_3_MONTHS;
    private List<PatientCase> currentCases = new ArrayList<>();
    private CaseSummary currentSummary;

    private ChipGroup presetCg;
    private TextView rangeTv, totalTv, previewSubtitleTv, emptyTv;
    private MaterialButtonToggleGroup statusTg;
    private MaterialSwitch includeListSw;
    private LinearLayout breakdownLayout, rolesLayout, complexityLayout, proceduresLayout;
    private View proceduresCard;
    private MaterialButton pdfBtn, csvBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_export_summary);
        UiUtils.setupScreen(this, getString(R.string.export_title), true);

        // 1. Who is exporting, and names for the case list.
        UserRepository userRepo = new UserRepository(this);
        user = userRepo.getUser(new SessionManager(this).getUserId());
        caseRepo = new CaseRepository(this);
        names = UiUtils.nameMap(userRepo.getAllUsers());

        // 2. Views.
        presetCg = findViewById(R.id.presetCg);
        rangeTv = findViewById(R.id.rangeTv);
        statusTg = findViewById(R.id.statusTg);
        includeListSw = findViewById(R.id.includeListSw);
        totalTv = findViewById(R.id.totalTv);
        previewSubtitleTv = findViewById(R.id.previewSubtitleTv);
        emptyTv = findViewById(R.id.emptyTv);
        breakdownLayout = findViewById(R.id.breakdownLayout);
        rolesLayout = findViewById(R.id.rolesLayout);
        complexityLayout = findViewById(R.id.complexityLayout);
        proceduresLayout = findViewById(R.id.proceduresLayout);
        proceduresCard = findViewById(R.id.proceduresCard);
        pdfBtn = findViewById(R.id.pdfBtn);
        csvBtn = findViewById(R.id.csvBtn);

        setUpForField(userRepo);
        setUpPresets();
        statusTg.addOnButtonCheckedListener((group, id, checked) -> { if (checked) refresh(); });
        includeListSw.setOnCheckedChangeListener((b, checked) -> refresh());
        pdfBtn.setOnClickListener(v -> export(true));
        csvBtn.setOnClickListener(v -> export(false));

        refresh();
    }

    // ---- settings -----------------------------------------------------------------------

    /** Residents see "Your cases"; attendings and the admin pick "all" or one resident. */
    private void setUpForField(UserRepository userRepo) {
        TextInputLayout forTil = findViewById(R.id.forTil);
        AutoCompleteTextView forAc = findViewById(R.id.forAc);
        TextView forSelfTv = findViewById(R.id.forSelfTv);

        if (user.isResident()) {
            forTil.setVisibility(View.GONE);
            forSelfTv.setVisibility(View.VISIBLE);
            forSelfTv.setText(getString(R.string.export_for_self_fmt, user.getDisplayName()));
            return;
        }
        forResidents.clear();
        forResidents.add(null);                        // position 0 = all
        forResidents.addAll(user.isAdmin() ? userRepo.getResidents() : userRepo.getResidentsOf(user.getId()));
        List<String> labels = new ArrayList<>();
        labels.add(getString(user.isAdmin() ? R.string.export_all_residents : R.string.export_all_my_residents));
        for (int i = 1; i < forResidents.size(); i++) {
            User r = forResidents.get(i);
            labels.add(r.getDisplayName() + " (" + getString(R.string.year_level_fmt, r.getYearLevel()) + ")");
        }
        UiUtils.setDropdown(forAc, labels);
        forAc.setText(labels.get(0), false);
        forAc.setOnItemClickListener((parent, view, position, id) -> {
            forPosition = position;
            refresh();
        });
    }

    private void setUpPresets() {
        for (String[] preset : PRESETS) {
            addPresetChip(preset[0], getString(getResources().getIdentifier(preset[1], "string", getPackageName())));
        }
        addPresetChip(CUSTOM, getString(R.string.export_preset_custom));

        presetCg.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            String key = (String) findViewById(checkedIds.get(0)).getTag();
            if (CUSTOM.equals(key)) {
                pickCustomRange();
            } else {
                applyPreset(key);
            }
        });
        // Default: last 3 months.
        for (int i = 0; i < presetCg.getChildCount(); i++) {
            Chip chip = (Chip) presetCg.getChildAt(i);
            if (ExportRange.LAST_3_MONTHS.equals(chip.getTag())) chip.setChecked(true);
        }
    }

    private void addPresetChip(String key, String label) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_filter_chip, presetCg, false);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(key);
        presetCg.addView(chip);
    }

    private void applyPreset(String key) {
        lastPresetKey = key;
        String[] range = ExportRange.preset(key, DateUtils.today());
        fromIso = range[0];
        toIso = range[1];
        refresh();
    }

    /** Material date range picker; cancelling goes back to the previous preset. */
    private void pickCustomRange() {
        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.export_pick_range)
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            fromIso = Instant.ofEpochMilli(selection.first).atZone(ZoneOffset.UTC).toLocalDate().toString();
            toIso = Instant.ofEpochMilli(selection.second).atZone(ZoneOffset.UTC).toLocalDate().toString();
            refresh();
        });
        picker.addOnNegativeButtonClickListener(v -> restorePresetChip());
        picker.addOnCancelListener(d -> restorePresetChip());
        picker.show(getSupportFragmentManager(), "range");
    }

    private void restorePresetChip() {
        for (int i = 0; i < presetCg.getChildCount(); i++) {
            Chip chip = (Chip) presetCg.getChildAt(i);
            if (lastPresetKey.equals(chip.getTag())) chip.setChecked(true);
        }
    }

    // ---- preview ------------------------------------------------------------------------

    /** Recomputes the summary from the settings and redraws the preview. */
    private void refresh() {
        // 1. Which cases.
        List<PatientCase> source;
        User one = forResidents.isEmpty() ? null : forResidents.get(forPosition);
        if (user.isResident()) source = caseRepo.getCasesForResident(user.getId());
        else if (one != null) source = caseRepo.getCasesForResident(one.getId());
        else if (user.isAdmin()) source = caseRepo.getAllCases();
        else source = caseRepo.getCasesForAttending(user.getId());
        currentCases = CaseSummary.filter(source, fromIso, toIso, isApprovedOnly());
        currentSummary = CaseSummary.of(currentCases);

        // 2. Header numbers.
        rangeTv.setText(ExportRange.label(fromIso, toIso));
        totalTv.setText(String.valueOf(currentSummary.getTotal()));
        previewSubtitleTv.setText(subjectLabel() + " · " + ExportRange.label(fromIso, toIso) + " · " + statusLabel());

        boolean empty = currentSummary.getTotal() == 0;
        emptyTv.setVisibility(empty ? View.VISIBLE : View.GONE);
        breakdownLayout.setVisibility(empty ? View.GONE : View.VISIBLE);
        proceduresCard.setVisibility(empty ? View.GONE : View.VISIBLE);
        pdfBtn.setEnabled(!empty);
        csvBtn.setEnabled(!empty);
        if (empty) return;

        // 3. Role and complexity share bars.
        rolesLayout.removeAllViews();
        for (String role : currentSummary.getRoles()) {
            addShareLine(rolesLayout, role, currentSummary.getRoleTotal(role), R.color.mv_primary);
        }
        complexityLayout.removeAllViews();
        addShareLine(complexityLayout, getString(R.string.export_routine), currentSummary.getRoutineTotal(), R.color.mv_primary);
        addShareLine(complexityLayout, getString(R.string.export_complex), currentSummary.getComplexTotal(), R.color.mv_secondary);
        addShareLine(complexityLayout, getString(R.string.export_untagged), currentSummary.getUntaggedTotal(), R.color.mv_outline);

        // 4. Expandable procedure rows.
        proceduresLayout.removeAllViews();
        for (CaseSummary.ProcedureRow r : currentSummary.getProcedures()) addProcedureRow(r);
    }

    private void addShareLine(LinearLayout parent, String label, int count, int colorRes) {
        View row = getLayoutInflater().inflate(R.layout.item_export_role, parent, false);
        int percent = Math.round(count * 100f / currentSummary.getTotal());
        ((TextView) row.findViewById(R.id.labelTv)).setText(label);
        ((TextView) row.findViewById(R.id.countTv)).setText(count + " (" + percent + "%)");
        LinearProgressIndicator bar = row.findViewById(R.id.shareBar);
        bar.setProgress(percent);
        bar.setIndicatorColor(ContextCompat.getColor(this, colorRes));
        bar.setTrackColor(ContextCompat.getColor(this, R.color.mv_surface_variant));
        parent.addView(row);
    }

    private void addProcedureRow(CaseSummary.ProcedureRow r) {
        View row = getLayoutInflater().inflate(R.layout.item_export_procedure, proceduresLayout, false);
        ((TextView) row.findViewById(R.id.procedureTv)).setText(r.getProcedure());
        ((TextView) row.findViewById(R.id.totalTv)).setText(String.valueOf(r.getTotal()));

        StringBuilder roles = new StringBuilder();
        for (String role : currentSummary.getRoles()) {
            int n = r.getRoleCount(role);
            if (n == 0) continue;
            if (roles.length() > 0) roles.append('\n');
            roles.append(role).append(": ").append(n);
        }
        ((TextView) row.findViewById(R.id.rolesTv)).setText(roles);
        ((TextView) row.findViewById(R.id.complexityTv)).setText(getString(R.string.export_complexity_line_fmt,
                r.getRoutine(), r.getComplex(), r.getUntagged()));

        View detail = row.findViewById(R.id.detailLayout);
        ImageView chevron = row.findViewById(R.id.chevronIv);
        row.findViewById(R.id.procedureRow).setOnClickListener(v -> {
            boolean open = detail.getVisibility() != View.VISIBLE;
            detail.setVisibility(open ? View.VISIBLE : View.GONE);
            chevron.animate().rotation(open ? 270 : 90).setDuration(150).start();
        });
        chevron.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.mv_text_muted)));
        proceduresLayout.addView(row);
    }

    // ---- export -------------------------------------------------------------------------

    private void export(boolean pdf) {
        File dir = new File(getCacheDir(), "exports");
        if (!dir.exists() && !dir.mkdirs()) {
            showError();
            return;
        }
        String subject = subjectLabel();
        String range = ExportRange.label(fromIso, toIso);
        File out = new File(dir, ExportRange.fileName(subject, fromIso, toIso, pdf ? "pdf" : "csv"));
        List<PatientCase> list = includeListSw.isChecked() ? currentCases : null;

        // 1. Write the file.
        try {
            if (pdf) {
                new PdfExporter(this).write(out, currentSummary, subject, range, statusLabel(), list, names);
            } else {
                try (Writer w = new OutputStreamWriter(new FileOutputStream(out), StandardCharsets.UTF_8)) {
                    w.write('﻿');   // BOM so Excel reads the en dash and accents correctly
                    w.write(CsvExporter.build(currentSummary, subject, range, statusLabel(), list, names));
                }
            }
        } catch (IOException e) {
            showError();
            return;
        }

        // 2. Hand it to the share sheet.
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", out);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType(pdf ? "application/pdf" : "text/csv");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.export_title) + " — " + subject);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(send, getString(R.string.export_share_title)));
        Snackbar.make(findViewById(R.id.main), getString(R.string.export_saved_fmt, out.getName()),
                Snackbar.LENGTH_LONG).setAnchorView(pdfBtn).show();
    }

    private void showError() {
        Snackbar.make(findViewById(R.id.main), R.string.export_failed, Snackbar.LENGTH_LONG).show();
    }

    // ---- labels -------------------------------------------------------------------------

    private boolean isApprovedOnly() {
        return statusTg.getCheckedButtonId() == R.id.approvedOnlyBtn;
    }

    private String statusLabel() {
        return getString(isApprovedOnly() ? R.string.export_status_approved : R.string.export_status_all);
    }

    private String subjectLabel() {
        if (user.isResident()) return user.getDisplayName();
        User one = forResidents.get(forPosition);
        if (one != null) return one.getDisplayName();
        return user.isAdmin() ? getString(R.string.export_all_residents)
                : getString(R.string.export_all_my_residents) + " (" + user.getDisplayName() + ")";
    }
}
