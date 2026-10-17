package com.itismob.s01.dumpit.theodore.mco2.ui.export;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.TextUtils;
import android.text.TextPaint;

import androidx.core.content.ContextCompat;

import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.util.CaseSummary;
import com.itismob.s01.dumpit.theodore.mco2.util.DateUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Export Case Summary (owner: Sanson) — draws the summary as an A4 PDF with Android's
 * built-in {@link PdfDocument}: header, summary tiles, a by-procedure table (roles and
 * complexity per procedure), and an optional case list. Long tables continue on new pages.
 * Patient names are never drawn.
 */
public class PdfExporter {

    private static final int PAGE_W = 595, PAGE_H = 842;     // A4 in points
    private static final float MARGIN = 40f;
    private static final float CONTENT_W = PAGE_W - 2 * MARGIN;
    private static final float BOTTOM_LIMIT = PAGE_H - 56f;
    private static final float ROW_H = 20f;

    private final int primary, primaryContainer, text, muted, stripe, line;
    private final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);

    private PdfDocument doc;
    private PdfDocument.Page page;
    private Canvas canvas;
    private int pageNumber;
    private float y;

    public PdfExporter(Context context) {
        primary = ContextCompat.getColor(context, R.color.mv_primary);
        primaryContainer = ContextCompat.getColor(context, R.color.mv_primary_container);
        text = ContextCompat.getColor(context, R.color.mv_text);
        muted = ContextCompat.getColor(context, R.color.mv_text_muted);
        stripe = ContextCompat.getColor(context, R.color.mv_background);
        line = ContextCompat.getColor(context, R.color.mv_outline);
    }

    /** Writes the PDF to {@code out}. {@code caseList} may be null to leave the list out. */
    public void write(File out, CaseSummary s, String subject, String range, String statusLabel,
                      List<PatientCase> caseList, Map<Long, String> names) throws IOException {
        doc = new PdfDocument();
        pageNumber = 0;
        try {
            // 1. First page: header band and the request details.
            newPage();
            drawHeaderBand();
            drawMeta("For", subject);
            drawMeta("Date range", range);
            drawMeta("Cases included", statusLabel);
            drawMeta("Generated", DateUtils.displayDateTime(System.currentTimeMillis()));
            y += 10;

            // 2. Summary tiles.
            drawTiles(new String[]{"Total cases", "Routine", "Complex", "Not yet tagged"},
                    new int[]{s.getTotal(), s.getRoutineTotal(), s.getComplexTotal(), s.getUntaggedTotal()});

            // 3. Role totals line.
            List<String> roleBits = new ArrayList<>();
            for (String role : s.getRoles()) roleBits.add(role + ": " + s.getRoleTotal(role));
            drawSectionTitle("Role in procedure");
            drawWrapped(TextUtils.join("   ·   ", roleBits), 10, muted);
            y += 8;

            // 4. By-procedure table.
            drawSectionTitle("Case counts by procedure");
            drawProcedureTable(s);

            // 5. Optional case list.
            if (caseList != null && !caseList.isEmpty()) {
                y += 14;
                ensureSpace(ROW_H * 3);
                drawSectionTitle("Case list (" + caseList.size() + ")");
                drawCaseList(caseList, names);
            }
            finishPage();
            try (FileOutputStream fos = new FileOutputStream(out)) {
                doc.writeTo(fos);
            }
        } finally {
            doc.close();
        }
    }

    // ---- page handling ------------------------------------------------------------------

    private void newPage() {
        pageNumber++;
        page = doc.startPage(new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create());
        canvas = page.getCanvas();
        y = MARGIN;
    }

    private void finishPage() {
        // Footer on every page.
        setText(8, muted, false);
        canvas.drawText("MedVault · Counts only — no patient identifiers", MARGIN, PAGE_H - 24, paint);
        String p = "Page " + pageNumber;
        canvas.drawText(p, PAGE_W - MARGIN - paint.measureText(p), PAGE_H - 24, paint);
        doc.finishPage(page);
    }

    /** Starts a new page if {@code needed} points do not fit. Returns true if it did. */
    private boolean ensureSpace(float needed) {
        if (y + needed <= BOTTOM_LIMIT) return false;
        finishPage();
        newPage();
        return true;
    }

    // ---- blocks -------------------------------------------------------------------------

    private void drawHeaderBand() {
        fill.setColor(primary);
        canvas.drawRect(0, 0, PAGE_W, 92, fill);
        setText(20, 0xFFFFFFFF, true);
        canvas.drawText("MedVault Case Summary", MARGIN, 46, paint);
        setText(10, primaryContainer, false);
        canvas.drawText("PGH Department of Obstetrics and Gynecology · Patient Case Log", MARGIN, 68, paint);
        y = 120;
    }

    private void drawMeta(String label, String value) {
        setText(10, muted, false);
        canvas.drawText(label, MARGIN, y, paint);
        setText(10, text, true);
        canvas.drawText(fit(value, CONTENT_W - 110), MARGIN + 110, y, paint);
        y += 16;
    }

    private void drawTiles(String[] labels, int[] values) {
        float gap = 10, w = (CONTENT_W - gap * (labels.length - 1)) / labels.length, h = 58;
        for (int i = 0; i < labels.length; i++) {
            float x = MARGIN + i * (w + gap);
            fill.setColor(i == 0 ? primary : primaryContainer);
            canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 8, 8, fill);
            setText(22, i == 0 ? 0xFFFFFFFF : text, true);
            canvas.drawText(String.valueOf(values[i]), x + 12, y + 30, paint);
            setText(9, i == 0 ? primaryContainer : muted, false);
            canvas.drawText(labels[i], x + 12, y + 47, paint);
        }
        y += h + 22;
    }

    private void drawSectionTitle(String title) {
        ensureSpace(ROW_H * 2);
        setText(12, text, true);
        canvas.drawText(title, MARGIN, y, paint);
        y += 14;
    }

    private void drawWrapped(String s, float size, int color) {
        setText(size, color, false);
        // Simple word wrap.
        StringBuilder lineText = new StringBuilder();
        for (String word : s.split(" ")) {
            String candidate = lineText.length() == 0 ? word : lineText + " " + word;
            if (paint.measureText(candidate) > CONTENT_W && lineText.length() > 0) {
                canvas.drawText(lineText.toString(), MARGIN, y, paint);
                y += size + 4;
                lineText = new StringBuilder(word);
            } else {
                lineText = new StringBuilder(candidate);
            }
        }
        if (lineText.length() > 0) {
            canvas.drawText(lineText.toString(), MARGIN, y, paint);
            y += size + 4;
        }
    }

    private void drawProcedureTable(CaseSummary s) {
        // Columns: Procedure | Total | each role | Routine | Complex | Untagged
        List<String> headers = new ArrayList<>();
        headers.add("Procedure");
        headers.add("Total");
        for (String role : s.getRoles()) headers.add(shortRole(role));
        headers.add("Routine");
        headers.add("Complex");
        headers.add("Untagged");
        float firstW = 160;
        float[] widths = new float[headers.size()];
        widths[0] = firstW;
        for (int i = 1; i < widths.length; i++) widths[i] = (CONTENT_W - firstW) / (widths.length - 1);

        drawTableHeader(headers, widths);
        int rowIndex = 0;
        for (CaseSummary.ProcedureRow r : s.getProcedures()) {
            if (ensureSpace(ROW_H)) drawTableHeader(headers, widths);
            List<String> cells = new ArrayList<>();
            cells.add(r.getProcedure());
            cells.add(String.valueOf(r.getTotal()));
            for (String role : s.getRoles()) cells.add(String.valueOf(r.getRoleCount(role)));
            cells.add(String.valueOf(r.getRoutine()));
            cells.add(String.valueOf(r.getComplex()));
            cells.add(String.valueOf(r.getUntagged()));
            drawRow(cells, widths, rowIndex++ % 2 == 1, false);
        }
        if (ensureSpace(ROW_H)) drawTableHeader(headers, widths);
        List<String> totals = new ArrayList<>();
        totals.add("All procedures");
        totals.add(String.valueOf(s.getTotal()));
        for (String role : s.getRoles()) totals.add(String.valueOf(s.getRoleTotal(role)));
        totals.add(String.valueOf(s.getRoutineTotal()));
        totals.add(String.valueOf(s.getComplexTotal()));
        totals.add(String.valueOf(s.getUntaggedTotal()));
        drawRow(totals, widths, false, true);
    }

    private void drawCaseList(List<PatientCase> cases, Map<Long, String> names) {
        List<String> headers = new ArrayList<>();
        String[] h = {"Case No.", "Date", "Procedure", "Resident", "Role", "Complexity", "Status"};
        for (String x : h) headers.add(x);
        float[] widths = {64, 58, 118, 96, 80, 52, 47};
        drawTableHeader(headers, widths);
        int i = 0;
        for (PatientCase c : cases) {
            if (ensureSpace(ROW_H)) drawTableHeader(headers, widths);
            String resident = names == null ? null : names.get(c.getResidentId());
            List<String> cells = new ArrayList<>();
            cells.add(c.getCaseNumber());
            cells.add(c.getProcedureDate());
            cells.add(c.getProcedure());
            cells.add(resident == null ? "" : resident);
            cells.add(c.getResidentRole());
            cells.add(c.getComplexity().isEmpty() ? "—" : c.getComplexity().charAt(0) + c.getComplexity().substring(1).toLowerCase());
            cells.add(c.isApproved() ? "Approved" : c.isFlagged() ? "Revise" : "Pending");
            drawRow(cells, widths, i++ % 2 == 1, false);
        }
    }

    private void drawTableHeader(List<String> headers, float[] widths) {
        fill.setColor(primaryContainer);
        canvas.drawRect(MARGIN, y, MARGIN + CONTENT_W, y + ROW_H, fill);
        setText(8, text, true);
        drawCells(headers, widths);
        y += ROW_H;
    }

    private void drawRow(List<String> cells, float[] widths, boolean striped, boolean bold) {
        if (striped) {
            fill.setColor(stripe);
            canvas.drawRect(MARGIN, y, MARGIN + CONTENT_W, y + ROW_H, fill);
        }
        if (bold) {
            fill.setColor(line);
            canvas.drawRect(MARGIN, y, MARGIN + CONTENT_W, y + 1, fill);
        }
        setText(8.5f, text, bold);
        drawCells(cells, widths);
        y += ROW_H;
    }

    /** First column left-aligned, the rest centred, each cut to fit its width. */
    private void drawCells(List<String> cells, float[] widths) {
        float x = MARGIN;
        float baseline = y + ROW_H / 2 + paint.getTextSize() / 3;
        for (int i = 0; i < cells.size(); i++) {
            String cell = fit(cells.get(i), widths[i] - 8);
            float tx = i == 0 ? x + 6 : x + (widths[i] - paint.measureText(cell)) / 2;
            canvas.drawText(cell, tx, baseline, paint);
            x += widths[i];
        }
    }

    // ---- helpers ------------------------------------------------------------------------

    private void setText(float size, int color, boolean bold) {
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
    }

    private String fit(String s, float width) {
        return TextUtils.ellipsize(s == null ? "" : s, paint, width, TextUtils.TruncateAt.END).toString();
    }

    private static String shortRole(String role) {
        switch (role) {
            case "Primary Surgeon": return "Primary";
            case "First Assist": return "1st Asst";
            case "Second Assist": return "2nd Asst";
            default: return role;
        }
    }
}
