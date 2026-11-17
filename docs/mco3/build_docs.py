"""Builds the MCO3 Word documents from the course templates.

    python3 docs/mco3/build_docs.py "<Final Project template.docx>" "<WBS template.docx>"

Writes docs/mco3/MedVault_MCO3_Technical_Documentation.docx and docs/mco3/MedVault_MCO3_WBS.docx.
Keeps each template's cover page and replaces the instruction text with the real content.
Needs python-docx and Pillow. Screenshots: docs/mco3/screenshots; diagrams: docs/mco3/diagrams.
"""
import copy
import io
import os
import re
import sys

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_COLOR_INDEX
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
SHOTS = os.path.join(HERE, "screenshots")
DIAG = os.path.join(HERE, "diagrams")
FONT = "Bookman Old Style"
TEAL = RGBColor(0x0A, 0x6B, 0x58)
HEADER_FILL = "E3F4EF"
BULLET_NUM_ID = None


# ------------------------------------------------------------------ low-level helpers
def set_font(run, size=11, bold=None, italic=None, color=None):
    run.font.name = FONT
    rpr = run._element.get_or_add_rPr()
    fonts = rpr.find(qn("w:rFonts"))
    if fonts is None:
        fonts = OxmlElement("w:rFonts")
        rpr.insert(0, fonts)
    for a in ("w:ascii", "w:hAnsi", "w:cs", "w:eastAsia"):
        fonts.set(qn(a), FONT)
    run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic
    if color is not None:
        run.font.color.rgb = color


def add_runs(par, text, size=11, color=None):
    """Adds text; **bold** and `code` spans are formatted."""
    for part in re.split(r"(\*\*[^*]+\*\*|`[^`]+`)", text):
        if not part:
            continue
        if part.startswith("**"):
            set_font(par.add_run(part[2:-2]), size, bold=True, color=color)
        elif part.startswith("`"):
            r = par.add_run(part[1:-1])
            set_font(r, size - 1, color=color)
            r.font.name = "Courier New"
            r._element.rPr.find(qn("w:rFonts")).set(qn("w:ascii"), "Courier New")
            r._element.rPr.find(qn("w:rFonts")).set(qn("w:hAnsi"), "Courier New")
        else:
            set_font(par.add_run(part), size, color=color)


def spacing(par, before=0, after=6, line=1.15):
    pf = par.paragraph_format
    pf.space_before = Pt(before)
    pf.space_after = Pt(after)
    pf.line_spacing = line


def ensure_bullets(doc):
    """Adds a bullet list definition to the template's numbering part; returns its numId."""
    numbering = doc.part.numbering_part.element
    abstract_id = "90"
    absn = OxmlElement("w:abstractNum")
    absn.set(qn("w:abstractNumId"), abstract_id)
    for lvl_i, (sym, indent) in enumerate([("•", 360), ("–", 720)]):
        lvl = OxmlElement("w:lvl")
        lvl.set(qn("w:ilvl"), str(lvl_i))
        for tag, val in (("w:start", "1"), ("w:numFmt", "bullet"), ("w:lvlText", sym), ("w:lvlJc", "left")):
            e = OxmlElement(tag)
            e.set(qn("w:val"), val)
            lvl.append(e)
        ppr = OxmlElement("w:pPr")
        ind = OxmlElement("w:ind")
        ind.set(qn("w:left"), str(indent + 360))
        ind.set(qn("w:hanging"), "360")
        ppr.append(ind)
        lvl.append(ppr)
        rpr = OxmlElement("w:rPr")
        f = OxmlElement("w:rFonts")
        f.set(qn("w:ascii"), "Arial")
        f.set(qn("w:hAnsi"), "Arial")
        rpr.append(f)
        lvl.append(rpr)
        absn.append(lvl)
    first_num = numbering.find(qn("w:num"))
    if first_num is not None:
        first_num.addprevious(absn)
    else:
        numbering.append(absn)
    num = OxmlElement("w:num")
    num.set(qn("w:numId"), "90")
    a = OxmlElement("w:abstractNumId")
    a.set(qn("w:val"), abstract_id)
    num.append(a)
    numbering.append(num)
    return "90"


class Writer:
    def __init__(self, doc, width_in):
        self.doc = doc
        self.width = width_in

    def h(self, level, text):
        style = {1: "Heading 1", 2: "Heading 2", 3: "Heading 3"}[level]
        p = self.doc.add_paragraph(style=style)
        size = {1: 15, 2: 12.5, 3: 11.5}[level]
        set_font(p.add_run(text), size, bold=True, color=TEAL if level < 3 else None)
        spacing(p, before={1: 18, 2: 12, 3: 8}[level], after=6)
        p.paragraph_format.keep_with_next = True
        return p

    def p(self, text, size=11, align=None, after=6, italic=False, color=None):
        par = self.doc.add_paragraph(style="normal")
        add_runs(par, text, size, color)
        if italic:
            for r in par.runs:
                r.italic = True
        if align:
            par.alignment = align
        spacing(par, after=after)
        return par

    def bullet(self, text, level=0, size=11):
        par = self.doc.add_paragraph(style="normal")
        ppr = par._p.get_or_add_pPr()
        numpr = OxmlElement("w:numPr")
        il = OxmlElement("w:ilvl")
        il.set(qn("w:val"), str(level))
        ni = OxmlElement("w:numId")
        ni.set(qn("w:val"), BULLET_NUM_ID)
        numpr.append(il)
        numpr.append(ni)
        ppr.append(numpr)
        add_runs(par, text, size)
        spacing(par, after=3)
        return par

    def numbered(self, items, size=11):
        for i, t in enumerate(items, 1):
            par = self.doc.add_paragraph(style="normal")
            par.paragraph_format.left_indent = Inches(0.3)
            par.paragraph_format.first_line_indent = Inches(-0.25)
            add_runs(par, f"{i}.  " + t, size)
            spacing(par, after=3)

    def table(self, header, rows, widths, size=9.5, header_size=None):
        t = self.doc.add_table(rows=1 + len(rows), cols=len(header))
        t.alignment = WD_TABLE_ALIGNMENT.CENTER
        self._borders(t)
        self._fix_widths(t, widths)
        for ci, w in enumerate(widths):
            for r in t.rows:
                r.cells[ci].width = Inches(w)
        for ci, text in enumerate(header):
            c = t.rows[0].cells[ci]
            self._shade(c, HEADER_FILL)
            par = c.paragraphs[0]
            add_runs(par, f"**{text}**", header_size or size)
            spacing(par, after=0, line=1.0)
        tr = t.rows[0]._tr
        trpr = tr.get_or_add_trPr()
        th = OxmlElement("w:tblHeader")
        th.set(qn("w:val"), "true")
        trpr.append(th)
        for ri, row in enumerate(rows, 1):
            for ci, text in enumerate(row):
                par = t.rows[ri].cells[ci].paragraphs[0]
                add_runs(par, str(text), size)
                spacing(par, after=0, line=1.0)
        self.doc.add_paragraph(style="normal")
        return t

    def image(self, path, width_in, caption=None):
        par = self.doc.add_paragraph(style="normal")
        par.alignment = WD_ALIGN_PARAGRAPH.CENTER
        par.add_run().add_picture(path, width=Inches(width_in))
        spacing(par, after=2)
        if caption:
            self.caption(caption)

    def caption(self, text):
        c = self.doc.add_paragraph(style="normal")
        c.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = c.add_run(text)
        set_font(r, 9.5, italic=True)
        spacing(c, after=10)

    def shot_grid(self, items, cols=4, img_w=1.3):
        """items: (screenshot file, caption). Borderless tables of phone screenshots, two rows per table
        so each table fits on one page (Pages will not start a taller table under a heading)."""
        per = cols * 2
        for k in range(0, len(items), per):
            self._shot_table(items[k:k + per], cols, img_w)

    def _shot_table(self, items, cols, img_w):
        rows = (len(items) + cols - 1) // cols
        t = self.doc.add_table(rows=rows, cols=cols)
        t.alignment = WD_TABLE_ALIGNMENT.CENTER
        self._fix_widths(t, [self.width / cols] * cols)
        for i, (name, cap) in enumerate(items):
            cell = t.rows[i // cols].cells[i % cols]
            cell.width = Inches(self.width / cols)
            par = cell.paragraphs[0]
            par.alignment = WD_ALIGN_PARAGRAPH.CENTER
            par.add_run().add_picture(phone_jpeg(name), width=Inches(img_w))
            spacing(par, after=2, line=1.0)
            c = cell.add_paragraph(style="normal")
            c.alignment = WD_ALIGN_PARAGRAPH.CENTER
            set_font(c.add_run(cap), 8.5, italic=True)
            spacing(c, after=8, line=1.0)
        for row in t.rows:
            row._tr.get_or_add_trPr().append(_cant_split())
        self.doc.add_paragraph(style="normal")

    def page_break(self):
        par = self.doc.add_paragraph(style="normal")
        par.add_run().add_break(WD_BREAK.PAGE)

    @staticmethod
    def _fix_widths(table, widths):
        tbl = table._tbl
        for gc, w in zip(tbl.tblGrid.findall(qn("w:gridCol")), widths):
            gc.set(qn("w:w"), str(int(w * 1440)))
        tblpr = tbl.tblPr
        tblw = tblpr.find(qn("w:tblW"))
        if tblw is None:
            tblw = OxmlElement("w:tblW")
            tblpr.append(tblw)
        tblw.set(qn("w:w"), str(int(sum(widths) * 1440)))
        tblw.set(qn("w:type"), "dxa")
        layout = OxmlElement("w:tblLayout")
        layout.set(qn("w:type"), "fixed")
        mar = tblpr.find(qn("w:tblCellMar"))
        look = tblpr.find(qn("w:tblLook"))
        if mar is not None:
            mar.addprevious(layout)
        elif look is not None:
            look.addprevious(layout)
        else:
            tblpr.append(layout)

    @staticmethod
    def _shade(cell, fill):
        tcpr = cell._tc.get_or_add_tcPr()
        shd = OxmlElement("w:shd")
        shd.set(qn("w:val"), "clear")
        shd.set(qn("w:color"), "auto")
        shd.set(qn("w:fill"), fill)
        tcpr.append(shd)

    @staticmethod
    def _borders(table):
        tblpr = table._tbl.tblPr
        b = OxmlElement("w:tblBorders")
        for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
            e = OxmlElement(f"w:{edge}")
            e.set(qn("w:val"), "single")
            e.set(qn("w:sz"), "4")
            e.set(qn("w:space"), "0")
            e.set(qn("w:color"), "9DB8B1")
            b.append(e)
        # Schema order inside tblPr: … jc, tblCellSpacing, tblInd, tblBorders, shd, tblLayout, tblCellMar, tblLook …
        look = tblpr.find(qn("w:tblLook"))
        if look is not None:
            look.addprevious(b)
        else:
            tblpr.append(b)
        mar = OxmlElement("w:tblCellMar")
        for edge, v in (("top", 40), ("left", 80), ("bottom", 40), ("right", 80)):
            e = OxmlElement(f"w:{edge}")
            e.set(qn("w:w"), str(v))
            e.set(qn("w:type"), "dxa")
            mar.append(e)
        b.addnext(mar)


def _cant_split():
    e = OxmlElement("w:cantSplit")
    e.set(qn("w:val"), "true")
    return e


_jpeg_cache = {}


def phone_jpeg(name):
    """Phone screenshots are 1280×2856 PNGs; shrink to a small JPEG so the .docx stays light."""
    if name not in _jpeg_cache:
        im = Image.open(os.path.join(SHOTS, name + ".png")).convert("RGB")
        im = im.resize((560, int(im.height * 560 / im.width)), Image.LANCZOS)
        buf = io.BytesIO()
        im.save(buf, "JPEG", quality=85)
        buf.seek(0)
        _jpeg_cache[name] = buf.getvalue()
    return io.BytesIO(_jpeg_cache[name])


def trimmed(path):
    """Diagram PNG with the empty white space at the bottom cut off."""
    im = Image.open(path).convert("RGB")
    px = im.load()
    w, h = im.size
    bottom = h - 1
    while bottom > 0 and all(px[x, bottom] == (255, 255, 255) for x in range(0, w, 7)):
        bottom -= 1
    im = im.crop((0, 0, w, min(h, bottom + 30)))
    buf = io.BytesIO()
    im.save(buf, "PNG", optimize=True)
    buf.seek(0)
    return buf


def remove_from(doc, first_index):
    """Deletes body paragraphs from first_index onwards (the final section properties stay)."""
    for p in doc.paragraphs[first_index:]:
        p._p.getparent().remove(p._p)


# ------------------------------------------------------------------ technical documentation
def build_final(template, out):
    global BULLET_NUM_ID
    doc = Document(template)
    BULLET_NUM_ID = ensure_bullets(doc)
    # Paragraphs 0–25 are the cover (25 holds the cover's section break); 26+ are the outline.
    assert doc.paragraphs[26].text.startswith("Technical Documentation Outline")
    remove_from(doc, 26)
    w = Writer(doc, 6.5)

    t = w.p("**Technical Documentation**", 16, WD_ALIGN_PARAGRAPH.CENTER, after=2, color=TEAL)
    w.p("MedVault — a patient case log and training progress tracker for OB-GYN residents", 11,
        WD_ALIGN_PARAGRAPH.CENTER, after=14, italic=True)

    w.h(2, "Contents")
    for line in ["1. Overview of the Project", "2. User-Interface  (2.1 Getting it running · 2.2 Demo walkthrough · "
                 "2.3 Screens)", "3. Developer Documentation", "      3.1 Architecture Overview (incl. use-case diagram)",
                 "      3.2 Codebase Overview", "      3.3 Database Schema (data dictionary)",
                 "Appendix A. Changes from the MCO1 proposal  ·  Appendix B. AI use disclosure"]:
        w.p(line, 10.5, after=1)

    # ============================================================ 1. Overview
    w.page_break()
    w.h(1, "1. Overview of the Project")
    w.p("**Purpose.** Roughly sixty residents of the Philippine General Hospital (PGH) Department of Obstetrics and "
        "Gynecology record the cases they handle in personal notebooks and spreadsheets. Those logs are hard to "
        "review, easy to lose and impossible to compare across residents. MedVault replaces them with one Android "
        "app that opens into one of three role-based views: **resident**, **attending** or **admin**.")
    w.p("**Objectives.**")
    for b in [
        "Give residents one standardized case entry form (case number, dates, age, gravidity, parity, TPAL, "
        "diagnosis, indication, procedure, anesthesia, outcome and their role) with dropdowns and an “Others” option.",
        "Make case ownership clear: a case number can be logged only once, by the first resident who logs it.",
        "Let the supervising attending review every case — tag it routine or complex, then approve it or flag it "
        "for revision with a remark.",
        "Show each resident their progress against the board's minimum surgical requirements for their year level, "
        "and show attendings and the admin the workload across residents.",
        "Remind residents about incomplete logs, review results and the next evaluation date.",
        "Export a case summary (PDF or CSV) for monthly evaluations.",
        "Protect patient privacy: the patient's name is visible only to the resident who logged the case "
        "(Data Privacy Act of 2012)."]:
        w.bullet(b)
    w.p("**Expected outcomes.** A complete, auditable training record per resident that attendings can review in "
        "minutes; faster monthly evaluations because the counts are already done; and earlier warning when a "
        "resident is behind on a required procedure or is carrying too much or too little of the workload.", after=8)
    w.p("**What was delivered.** A native Android app (Java, XML layouts, Material 3) with all three role views, "
        "the case form with ownership lock and edit history, the review workflow, dashboards with charts, "
        "search and filters, in-app and phone notifications with a daily reminder check, export to PDF/CSV, "
        "profile management and admin account management. All data is stored on the phone in SQLite — the course "
        "does not require a backend server, so the Firebase sync described in the proposal was not built "
        "(see Appendix A). The app ships with realistic sample data (15 accounts, about 400 cases); no real patient "
        "data is used.")

    # ============================================================ 2. UI
    w.page_break()
    w.h(1, "2. User-Interface")
    w.h(2, "2.1 Getting the app running")
    w.table(["What", "Details"], [
        ["Requirements", "Android Studio (2025 or newer) with its bundled JDK; an emulator or phone on Android 8.0 "
                         "(API 26) or newer. The app targets API 37."],
        ["Open the project", "Android Studio → File → Open → choose the project folder → wait for Gradle sync."],
        ["Run", "Select the `app` run configuration and a device, then press Run (▶). The app starts at Log-In."],
        ["From a terminal", "`./gradlew installDebug`, then open MedVault on the device."],
        ["Run the tests", "`./gradlew testDebugUnitTest` (115 unit tests for the app's logic)."],
        ["First launch", "Sample accounts and cases are created automatically. On Android 13+ the app asks to "
                         "send notifications — choose Allow to see phone reminders."],
        ["Reset sample data", "Settings → Apps → MedVault → Storage → Clear storage (or "
                              "`adb shell pm clear com.itismob.s01.dumpit.theodore.mco2`)."],
    ], [1.5, 5.0])
    w.p("**Demo accounts** (password `medvault123`; the Log-In screen also has one-tap demo chips):")
    w.table(["Role", "Email", "What to try"], [
        ["Resident", "elara.deguzman@pgh.ph", "Dashboard, My Cases, New Log, edit a case, Alerts, Export"],
        ["Attending", "roberto.cruz@pgh.ph", "Dashboard, My Residents, Review queue, Search, Export"],
        ["Admin", "admin@pgh.ph", "Department overview, Users, Add account, Edit user"],
    ], [1.0, 2.1, 3.4])

    w.h(2, "2.2 Demonstrating the basic functionality")
    w.p("This ten-minute walkthrough touches every major feature:")
    w.numbered([
        "Log in as the **resident**. The dashboard shows cases logged and approved, the next evaluation date, "
        "progress bars against the year-level minimums and charts by procedure, role, complexity and month.",
        "Open **My Cases**, filter by status, and open a case. Tap **Edit case**, fill in the histopathology / "
        "outcome and save — the change appears under **Edit history**.",
        "Tap **New Log** and enter a case number that another resident already owns: the form answers "
        "“Case already claimed by another resident”. Saving with empty fields highlights each missing field.",
        "Open **Search** from My Cases, type “cesarean”, open **Filters** and choose Complex.",
        "Open **Alerts**: reminders for incomplete logs and the coming evaluation. The same reminders appear in "
        "the phone's notification shade; tapping one opens Alerts.",
        "Tap the download icon to **Export** a summary for a date range and share the PDF or CSV.",
        "Log out and log in as the **attending**. Review the dashboard, open **Review**, choose a pending case, "
        "tag it Complex, choose Approve and submit.",
        "From **My Residents** use the search icon to find residents by name, year level or medical school.",
        "Log out and log in as the resident again: the approval arrives as a phone notification.",
        "Log in as the **admin**: department totals, the user list, **Add account** (with validation) and "
        "**Edit account** (role, year level, supervising attending, deactivate).",
    ])

    w.h(2, "2.3 Screens")
    w.p("All screenshots were taken on a Pixel 9 Pro emulator (Android 16) with the sample data.", 10, italic=True)
    w.h(3, "Log-In and phone notifications")
    w.shot_grid([("01_login", "Log-In with demo account chips"),
                 ("27_phone_notifications", "Reminders in the phone's notification shade"),
                 ("22_res_alerts", "Alerts tab (in-app notifications)")])
    w.page_break()
    w.h(3, "Resident")
    w.shot_grid([("02_res_dashboard", "Resident dashboard: totals, evaluation, requirements"),
                 ("03_res_dashboard2", "Accomplished cases by procedure"),
                 ("04_res_dashboard3", "By role and by complexity"),
                 ("05_res_dashboard4", "Monthly activity, awaiting review, for revision"),
                 ("06_res_mycases", "My Cases with status filters"),
                 ("07_res_case_detail", "Case details (patient name visible to the owner only)"),
                 ("13_edit_history", "Edit history after a change"),
                 ("10_res_edit", "Edit Case Log form"),
                 ("15_new_log_validation", "New Log: required-field checks"),
                 ("16_new_log_lock", "Case ownership lock"),
                 ("18_res_search_results", "Search My Cases"),
                 ("19_res_filters", "Filter sheet (rotation, role, complexity, OB/GYN)"),
                 ("20_res_profile", "My Profile"),
                 ("24_res_edit_profile2", "Edit Profile: certifications, change password"),
                 ("25_res_export", "Export Case Summary: options and preview"),
                 ("26_res_export2", "Export preview by procedure; PDF / CSV")])
    w.page_break()
    w.h(3, "Attending")
    w.shot_grid([("30_att_dashboard", "Attending dashboard: review summary, cases per resident"),
                 ("31_att_dashboard2", "Types of cases per resident (swipe)"),
                 ("33_att_dashboard4", "Resident progress and workload distribution"),
                 ("34_att_residents", "My Residents with cases waiting"),
                 ("35_att_resident_detail", "A resident's dashboard and case history"),
                 ("36_att_resident_search", "Search Residents (whole department)"),
                 ("37_att_resident_filters", "Resident filters: year level, school, only mine"),
                 ("38_att_review_queue", "Cases to Review, oldest first"),
                 ("40_att_review2", "Review Case: complexity, decision, comments"),
                 ("41_att_case_search", "Search Cases (all residents)"),
                 ("42_att_case_filters", "Attending filters: resident, age, status"),
                 ("44_att_alerts", "Attending alerts: new cases to review"),
                 ("45_att_profile", "Attending profile")])
    w.page_break()
    w.h(3, "Admin")
    w.shot_grid([("50_admin_dashboard", "Department Overview"),
                 ("51_admin_dashboard2", "Cases per year level and workload"),
                 ("52_admin_users", "User Management"),
                 ("53_admin_edit_user", "Edit Account: role, year, attending, status"),
                 ("55_admin_add_account", "Add Account"),
                 ("56_admin_add_validation", "Add Account validation (duplicate email)")])

    # ============================================================ 3. Developer docs
    w.page_break()
    w.h(1, "3. Developer Documentation")
    w.h(2, "3.1 Architecture Overview")
    w.p("MedVault is a single Android application; there is no separate server. Everything — accounts, cases, "
        "notifications and reference lists — lives on the phone. The code is split into four layers so that each "
        "class has one job:")
    for b in [
        "**Presentation** (`ui/`): Activities and Fragments with XML layouts. `MainActivity` hosts the Universal "
        "Task Bar (bottom navigation) and swaps in the tab Fragments for the signed-in role; every other screen is "
        "its own Activity.",
        "**Logic helpers** (`util/`): plain Java classes with no Android code — counting, filtering, validation, "
        "notification rules, export text and password hashing. Because they are plain Java they are covered by "
        "JUnit tests that run on the computer.",
        "**Data** (`data/`): repositories (`UserRepository`, `CaseRepository`, `NotificationRepository`, "
        "`ReferenceRepository`) and `SessionManager`. Screens never write SQL; they ask a repository.",
        "**Storage**: an SQLite database (`medvault.db`, managed by `DbHelper`), SharedPreferences for the "
        "login session, and `assets/reference_lists.json` for the dropdown lists and board minimums.",
        "**Android platform services**: NotificationManager and AlarmManager for reminders, PdfDocument and "
        "FileProvider for exports and the share sheet, the photo picker, and the MPAndroidChart library."]:
        w.bullet(b)
    w.image(trimmed(os.path.join(DIAG, "architecture.png")), 6.2, "Figure 1. System architecture")
    w.p("**How a request flows — example: an attending approves a case.** `CaseReviewActivity` checks the input "
        "with `ReviewValidator`, then calls `CaseRepository.reviewCase(…)`. The repository updates the case's "
        "status, complexity, remarks and reviewer in SQLite and asks `NotificationRepository` to add a “Case "
        "approved” notification for the resident. The next time the resident opens the app (or when the daily "
        "8:00 alarm fires), `PhoneNotifier` posts it to the phone's notification shade and the Alerts badge "
        "shows the unread count.")
    w.p("**Case life cycle.** A new case starts as **Pending**. The attending either **approves** it (final) or "
        "**flags it for revision** with a remark. A flagged case can be edited by its resident and returns to the "
        "attending's queue; approved cases are locked. Cases are never deleted — the edit history keeps every "
        "change.")

    w.h(3, "Use-case diagram")
    w.image(trimmed(os.path.join(DIAG, "use_case.png")), 6.5, "Figure 2. Use-case diagram")
    w.p("The diagram has five actors. **Resident**, **Attending** and **Admin** are people; each is a kind of "
        "**signed-in user** (the hollow-triangle lines), so all three share the four use cases along the bottom. "
        "The **System clock** is the daily alarm that triggers reminders. Explicitly:")
    w.table(["Actor", "Use case", "What happens"], [
        ["Resident", "Log patient case", "Fills the standardized form. «include» Check case ownership lock: if the "
                                         "case number is already owned by another resident the save is refused."],
        ["Resident", "Edit case log", "Only while the case is Pending or For Revision. Every changed field is "
                                      "written to the edit history."],
        ["Resident", "View my cases and case details", "Chronological list with status badges; details include "
                                                       "the attending's complexity tag and remarks."],
        ["Resident", "Search and filter my cases", "By case number, diagnosis or procedure; filters for date, "
                                                   "rotation, role, complexity and OB/GYN."],
        ["Resident", "View my dashboard and requirements", "Totals, charts, progress against board minimums, "
                                                           "countdown to the next evaluation."],
        ["Attending", "Review case", "Tags routine/complex and approves or flags with a remark. «include» Notify "
                                     "user: the resident gets an in-app and phone notification."],
        ["Attending", "View my residents and their progress", "Residents they supervise, case counts, cases "
                                                              "waiting; opens a resident's dashboard and history."],
        ["Attending", "Search residents", "Whole department by surname, first name, year level, medical school; "
                                          "“only my residents” switch."],
        ["Attending", "Search and filter cases (all residents)", "Adds resident, patient age bracket and status "
                                                                  "filters; can include residents they do not "
                                                                  "supervise."],
        ["Attending", "View attending dashboard + workload", "Review totals, cases per resident, case types, "
                                                             "requirement progress and workload vs. year average."],
        ["Admin", "Add account", "Creates resident, attending or admin accounts (residents cannot self-register)."],
        ["Admin", "Edit role, year level, supervising attending", "Reassigns roles and supervision."],
        ["Admin", "Deactivate / reactivate account", "A deactivated user cannot sign in."],
        ["Admin", "View department overview", "Department totals, cases per year level, workload."],
        ["Any signed-in user", "Log in / log out", "Session is remembered until log-out."],
        ["Any signed-in user", "Edit profile, change password", "Rotation, training, certifications, photo; "
                                                               "password change needs the current password."],
        ["Any signed-in user", "View notifications", "Facebook-style list with unread filter and mark-all-read."],
        ["Any signed-in user", "Export case summary", "Counts by procedure, role and complexity for a date range "
                                                      "as PDF or CSV; never includes patient names."],
        ["System clock", "Generate daily reminders", "Every day at 8:00 creates incomplete-log and evaluation "
                                                     "reminders. «include» Notify user."],
    ], [1.15, 1.9, 3.45], size=9)

    # ---------------------------------------------------------- 3.2 Codebase
    w.page_break()
    w.h(2, "3.2 Codebase Overview")
    w.p("The project is a standard single-module Android Studio project. Package: "
        "`com.itismob.s01.dumpit.theodore.mco2`. About 10,000 lines of Java in 71 source files, 51 XML layouts "
        "and 19 unit-test classes.")
    w.h(3, "Technology stack")
    w.table(["Part", "Choice"], [
        ["Language / UI", "Java 11, XML layouts with findViewById, Material Components 1.14 (Material 3 theme)"],
        ["Navigation", "Fragments for the bottom-bar tabs inside MainActivity; Activities for every other screen"],
        ["Lists", "RecyclerView with Adapter + ViewHolder (bindData); ViewPager2 for swipeable panels"],
        ["Storage", "SQLite through SQLiteOpenHelper (DbHelper); SharedPreferences for the session"],
        ["Charts", "MPAndroidChart 3.1.0 (bar, horizontal bar, line, pie)"],
        ["Notifications", "NotificationManager (channel “Reminders and reviews”), AlarmManager daily check, "
                          "POST_NOTIFICATIONS permission on Android 13+"],
        ["Export", "android.graphics.pdf.PdfDocument for PDF; plain text CSV; FileProvider + share sheet"],
        ["Build / tests", "Gradle (AGP 9.4), minSdk 26, targetSdk 37; JUnit 4"],
    ], [1.4, 5.1])
    w.h(3, "Folder and package structure")
    w.table(["Location", "Responsibility", "Main classes"], [
        ["MainActivity", "Home host for all roles; Universal Task Bar; unread badge; asks for notification "
                         "permission and arms the daily reminder", "MainActivity"],
        ["model/", "Plain data objects with private fields, getters and setters, plus the allowed values "
                   "(status, complexity, category, role, notification type)",
         "User, PatientCase, CaseEdit, AppNotification, Requirement"],
        ["data/", "The only code that touches SQLite or SharedPreferences",
         "DbHelper, UserRepository, CaseRepository, NotificationRepository, ReferenceRepository, SessionManager, "
         "SampleData"],
        ["util/", "Plain-Java logic, unit-tested",
         "CaseStats, CaseFilter, CaseValidator, CaseDiff, ReviewValidator, AccountValidator, NotificationRules, "
         "PushRules, ExportRange, CsvExporter, PasswordHasher, ResidentSearch, WorkloadStats…"],
        ["ui/auth", "Log-In", "LoginActivity"],
        ["ui/resident, ui/cases", "Resident dashboard; case list, form, details, search",
         "ResidentDashboardFragment, CaseListFragment, CaseFormActivity, CaseDetailActivity, CaseSearchActivity"],
        ["ui/attending, ui/review, ui/search", "Attending dashboard, residents, review, resident search",
         "AttendingDashboardFragment, ResidentListFragment, ResidentDetailActivity, ReviewQueueFragment, "
         "CaseReviewActivity, ResidentSearchActivity"],
        ["ui/admin", "Department overview and account management",
         "AdminDashboardFragment, UserManagementFragment, AddAccountActivity, EditUserActivity"],
        ["ui/profile", "Profile and edit profile", "ProfileFragment, EditProfileActivity"],
        ["ui/notifications", "Notifications page, reminders, phone notifications, daily alarm",
         "NotificationsFragment, ReminderGenerator, PhoneNotifier, ReminderAlarm"],
        ["ui/export", "Export Case Summary preview, PDF builder", "ExportSummaryActivity, PdfExporter"],
        ["ui/common", "Pieces every screen reuses", "CaseAdapter, CaseViewHolder, StatusBadge, UiUtils"],
        ["res/", "51 layouts; one strings file per feature (strings_<feature>.xml); colours and theme",
         "activity_*.xml, fragment_*.xml, item_*.xml"],
        ["assets/", "Dropdown lists, board minimums, evaluation dates", "reference_lists.json"],
        ["app/src/test", "19 JUnit test classes, 115 tests", "CaseStatsTest, CaseFilterTest, PushRulesTest, "
                                                            "PasswordHasherTest…"],
    ], [1.35, 2.45, 2.7], size=9)
    w.h(3, "Major components and their responsibilities")
    for b in [
        "**DbHelper** creates the six tables (version 3) and upgrades older installs without losing data "
        "(v2 added the phone-notification flag, v3 replaced plain passwords with hashes).",
        "**SampleData** seeds 15 accounts and about 400 realistic cases the first time the app opens, relative "
        "to today's date, so every screen has something to show.",
        "**UserRepository** — sign-in (`authenticate`), accounts, roles, supervision, deactivation. "
        "Passwords pass through **PasswordHasher** (salted PBKDF2-SHA256) before they are saved.",
        "**CaseRepository** — cases, the ownership lock (`isCaseNumberTaken`), updates with edit history "
        "(`updateCase`, via **CaseDiff**), and reviews (`reviewCase`), which also create notifications.",
        "**NotificationRepository** — the in-app list, unread counts, de-duplication keys and the "
        "“posted to phone” flag.",
        "**ReferenceRepository** — copies `reference_lists.json` into SQLite on first run and serves the "
        "dropdowns (with an “Others” option), procedure categories, board minimums and evaluation dates.",
        "**SessionManager** — remembers who is signed in until they log out.",
        "**NotificationRules / ReminderGenerator** decide and save reminders; **PushRules / PhoneNotifier** decide "
        "which unread notifications go to the phone (at most three plus a summary) and post them; "
        "**ReminderAlarm** runs the daily 8:00 check and re-arms itself after a reboot.",
        "**CaseStats, ChartBuckets, ProgressSummary, WorkloadStats** compute every number on the dashboards; "
        "**CaseFilter, ResidentSearch, UserFilter** power the search screens; **CaseValidator, ReviewValidator, "
        "AccountValidator** check the forms (including the TPAL rule).",
        "**ExportRange, CaseSummary, CsvExporter, PdfExporter** build the export for a date range."]:
        w.bullet(b)
    w.h(3, "Screen ownership")
    w.table(["Member", "Screens (classes)"], [
        ["Chiuten", "Log-In (LoginActivity); Admin Add Account (AddAccountActivity); Attending Review "
                    "(CaseReviewActivity, ReviewQueueFragment)"],
        ["Dumpit", "Resident Dashboard (ResidentDashboardFragment); List of Patient Case Log (CaseListFragment); "
                   "Resident Search & Filter (CaseSearchActivity — resident filters)"],
        ["Estrella", "Attending Dashboard (AttendingDashboardFragment); Patient Case Log new / edit / history "
                     "(CaseFormActivity, CaseDetailActivity); Attending Case Search & Filter + Results"],
        ["Navato", "Profile (ProfileFragment, EditProfileActivity); Attending – Resident List (ResidentListFragment, "
                   "ResidentDetailActivity); Resident – Search Results"],
        ["Sanson", "Attending – Resident Search & Results (ResidentSearchActivity); Notifications & Reminders "
                   "(NotificationsFragment, ReminderGenerator, PhoneNotifier, ReminderAlarm); Export Case Summary "
                   "(ExportSummaryActivity, PdfExporter); foundation: data layer, Universal Task Bar, admin "
                   "user management"],
    ], [1.0, 5.5], size=9.5)
    w.h(3, "Conventions")
    for b in [
        "Each class starts with a short Javadoc naming its screen and owner; longer methods use numbered step "
        "comments (`// 1. …`).",
        "View ids follow the course style (`emailEt`, `loginBtn`, `casesRv`); every Activity's root layout id is "
        "`main` and uses the shared toolbar include.",
        "All visible text lives in string resources, one file per feature, so group members do not edit the same "
        "file.",
        "Logic is written test-first in `util/`; the quality gate before every commit is "
        "`./gradlew testDebugUnitTest assembleDebug`.",
        "Every change is logged with a time and author in `CHANGELOG.md`; screen owners and team rules are in "
        "`AGENTS.md`."]:
        w.bullet(b)

    # ---------------------------------------------------------- 3.3 Database
    w.page_break()
    w.h(2, "3.3 Database Schema")
    w.p("MedVault uses one SQLite database, `medvault.db` (schema version 3), with six tables. The repositories "
        "keep the links between tables consistent (SQLite foreign-key enforcement is not switched on). Dates are "
        "stored as ISO text (`yyyy-MM-dd`); timestamps are milliseconds since 1 January 1970.")
    w.image(trimmed(os.path.join(DIAG, "database.png")), 6.5, "Figure 3. Tables and relationships")
    cols = ["Column", "Type", "Key / rule", "Description"]
    widths = [1.55, 0.8, 1.15, 3.0]
    w.h(3, "Table: users — every account (residents, attendings, admins)")
    w.table(cols, [
        ["id", "INTEGER", "PK, auto", "Unique account number."],
        ["email", "TEXT", "NOT NULL, UNIQUE", "Sign-in email; matched without regard to capital letters."],
        ["password", "TEXT", "NOT NULL", "Salted PBKDF2-SHA256 hash, `pbkdf2$iterations$salt$hash`. The typed "
                                         "password is never stored."],
        ["role", "TEXT", "NOT NULL", "RESIDENT, ATTENDING or ADMIN."],
        ["first_name, last_name", "TEXT", "NOT NULL", "Name shown as “Dr. First Last”."],
        ["active", "INTEGER", "NOT NULL, default 1", "1 = can sign in; 0 = deactivated by the admin."],
        ["specialty", "TEXT", "default ''", "e.g. Obstetrics and Gynecology."],
        ["medical_school", "TEXT", "default ''", "From the medical-schools reference list."],
        ["residency_training", "TEXT", "default ''", "Residency program."],
        ["photo_uri", "TEXT", "default ''", "Profile picture on the phone; empty shows initials."],
        ["certifications", "TEXT", "default ''", "Certifications, one per line."],
        ["year_level", "INTEGER", "default 0", "Residents only: 1–4."],
        ["attending_id", "INTEGER", "→ users.id", "Residents only: supervising attending (0 = none)."],
        ["rotation", "TEXT", "default ''", "Residents only: current rotation."],
        ["sub_specialty", "TEXT", "default ''", "Attendings only."],
        ["years_experience", "INTEGER", "default 0", "Attendings only."],
        ["hospital_affiliations", "TEXT", "default ''", "Attendings only; one per line."],
        ["fellowship_training", "TEXT", "default ''", "Attendings only."],
    ], widths, size=9)
    w.h(3, "Table: cases — one row per logged patient case")
    w.table(cols, [
        ["case_number", "TEXT", "PK", "Hospital case number, e.g. 2026-00031. Being the primary key is what "
                                     "enforces the ownership lock."],
        ["resident_id", "INTEGER", "NOT NULL → users.id", "Resident who logged (owns) the case."],
        ["patient_name", "TEXT", "private", "Shown only to the owning resident. Never exported, never in a "
                                            "notification, stored as “(private)” in the edit history."],
        ["date_admitted, date_discharged", "TEXT", "ISO date", "Empty discharge date = not yet discharged "
                                                               "(log counts as incomplete)."],
        ["patient_age", "INTEGER", "", "Age in years."],
        ["gravidity, parity", "INTEGER", "", "Number of pregnancies and deliveries."],
        ["tpal", "TEXT", "T-P-A-L", "Term, preterm, abortions, living, e.g. 1-0-0-1; checked against "
                                     "gravidity and parity."],
        ["category", "TEXT", "default 'OB'", "OB or GYN; set from the procedure."],
        ["diagnosis, indication", "TEXT", "", "From the reference lists or typed under “Others”."],
        ["procedure_name, procedure_date", "TEXT", "", "Procedure performed and its date."],
        ["anesthesia", "TEXT", "", "Type of anesthesia."],
        ["outcome", "TEXT", "", "Histopathology / outcome; empty = pending (log counts as incomplete)."],
        ["resident_role", "TEXT", "", "Primary Surgeon, First Assist, Second Assist or Observer."],
        ["rotation", "TEXT", "", "Rotation the case was logged under."],
        ["status", "TEXT", "NOT NULL, default 'PENDING'", "PENDING, APPROVED or FLAGGED (for revision)."],
        ["complexity", "TEXT", "", "ROUTINE or COMPLEX, set by the attending; empty until reviewed."],
        ["remarks", "TEXT", "", "Attending's comment; required when flagging."],
        ["reviewer_id", "INTEGER", "→ users.id", "Attending who reviewed (0 = not yet reviewed)."],
        ["date_reviewed", "TEXT", "ISO date", "When it was reviewed."],
        ["created_at, updated_at", "INTEGER", "millis", "When the case was logged and last changed."],
    ], widths, size=9)
    w.h(3, "Table: case_edits — edit history")
    w.table(cols, [
        ["id", "INTEGER", "PK, auto", "Unique edit number."],
        ["case_number", "TEXT", "NOT NULL → cases", "The case that was edited."],
        ["field", "TEXT", "NOT NULL", "Name of the field that changed, e.g. “Histopathology / Outcome”."],
        ["old_value, new_value", "TEXT", "", "Value before and after; patient names are stored as “(private)”."],
        ["edited_at", "INTEGER", "NOT NULL, millis", "When the edit was saved."],
        ["editor_id", "INTEGER", "NOT NULL → users.id", "Who made the edit."],
    ], widths, size=9)
    w.h(3, "Table: notifications — in-app list and phone notifications")
    w.table(cols, [
        ["id", "INTEGER", "PK, auto", "Unique notification number (also used as the phone notification id)."],
        ["user_id", "INTEGER", "NOT NULL → users.id", "Who receives it. Indexed (idx_notifs_user)."],
        ["type", "TEXT", "NOT NULL", "APPROVED, FLAGGED, INCOMPLETE, EVALUATION or NEW_CASE."],
        ["title, message", "TEXT", "NOT NULL", "Text shown in the list and on the phone (no patient names)."],
        ["case_number", "TEXT", "optional → cases", "Case the notification is about; tapping opens it."],
        ["dedup_key", "TEXT", "default ''", "Stops a reminder being added twice, e.g. INCOMPLETE:2026-00031."],
        ["created_at", "INTEGER", "NOT NULL, millis", "When it was created; the list is newest first."],
        ["is_read", "INTEGER", "NOT NULL, default 0", "1 once opened or marked read."],
        ["is_pushed", "INTEGER", "NOT NULL, default 0", "1 once posted to the phone's notification shade."],
    ], widths, size=9)
    w.h(3, "Table: reference_items — dropdown lists")
    w.table(cols, [
        ["id", "INTEGER", "PK, auto", "Unique item number."],
        ["list_name", "TEXT", "NOT NULL", "procedures, diagnoses, indications, anesthesia, outcomes, residentRoles, "
                                          "rotations, medicalSchools or evaluationDates."],
        ["value", "TEXT", "NOT NULL", "The item shown in the dropdown (or an evaluation date)."],
        ["extra", "TEXT", "default ''", "Procedures only: OB or GYN category."],
        ["position", "INTEGER", "NOT NULL", "Order within the list."],
    ], widths, size=9)
    w.h(3, "Table: requirements — board minimums per year level")
    w.table(cols, [
        ["id", "INTEGER", "PK, auto", "Unique row number."],
        ["year_level", "INTEGER", "NOT NULL", "Resident year level, 1–4."],
        ["procedure_name", "TEXT", "NOT NULL", "Procedure, matching a value in the procedures list."],
        ["minimum", "INTEGER", "NOT NULL", "Approved cases needed for that year level."],
    ], widths, size=9)
    w.h(3, "Other stored data")
    w.table(["Store", "Key / file", "Contents"], [
        ["SharedPreferences “medvault_session”", "user_id, role, last_email",
         "Who is signed in (removed on log-out); last email pre-fills the Log-In form."],
        ["App asset", "reference_lists.json",
         "Source for reference_items and requirements, copied into SQLite on first run."],
        ["App cache", "cache/exports/",
         "Exported PDF/CSV files, shared through FileProvider."],
    ], [2.0, 1.6, 2.9], size=9)

    # ---------------------------------------------------------- appendices
    w.h(1, "Appendix A. Changes from the MCO1 proposal")
    w.table(["Proposal", "Final app", "Why"], [
        ["Firebase Authentication and Cloud Firestore to sync the three views",
         "Accounts and cases are stored on the phone in SQLite; passwords are salted hashes",
         "The course does not require a backend; all features work on one device for the demo."],
        ["Reference lists downloaded over HTTPS and cached",
         "Lists ship inside the app (reference_lists.json) and are cached in SQLite",
         "No server to host the file; the cache design is the same."],
        ["AlarmManager / NotificationManager reminders", "Built as proposed: daily 8:00 check and phone "
                                                         "notifications, plus the in-app Alerts tab", "—"],
        ["All other functions in the scope of work", "Built as proposed", "—"],
    ], [2.1, 2.4, 2.0], size=9)
    w.h(1, "Appendix B. AI use disclosure")
    w.p("Parts of MedVault and this document were produced with the help of Claude Code (Anthropic), directed by "
        "group members under the course's generative-AI policy. Every change is listed with its time and author in "
        "the repository's CHANGELOG.md, and the generated code was reviewed, unit-tested and checked on the "
        "emulator by the group.")
    doc.save(out)


# ------------------------------------------------------------------ work breakdown structure
def build_wbs(template, out):
    doc = Document(template)
    # Title
    title = doc.paragraphs[0]
    for r in title.runs[1:]:
        r.text = ""
    title.runs[0].text = "Work Breakdown Structure"
    # Cover table: course output / programs / app / members
    cells = [p for row in doc.tables[0].rows for c in row.cells for p in c.paragraphs]
    prog = next(p for p in cells if p.text.startswith("BSCS"))
    app = next(p for p in cells if p.text.startswith("iVolunteer"))
    members = next(p for p in cells if p.text.startswith("Rizal"))
    app.runs[0].text = "MedVault: Patient Case Log and Training Progress Tracker"

    def rewrite(par, pieces):
        """pieces: (text, superscript?, highlight?) — each new run copies the first run's formatting."""
        model = copy.deepcopy(par.runs[0]._element)
        for r in list(par.runs):
            r._element.getparent().remove(r._element)
        for _ in pieces:
            par._p.append(copy.deepcopy(model))
        for run, (text, sup, hl) in zip(par.runs, pieces):
            run.text = text
            run.font.superscript = sup
            if hl:
                run.font.highlight_color = WD_COLOR_INDEX.YELLOW

    # Degree programs are not in the project files — leave a highlighted blank for the group.
    rewrite(prog, [("ITISMOB ", False, False), ("<section>", False, True), (" · ", False, False),
                   ("<programs, e.g. BSIT", False, True), ("1", True, True), (", BSIS", False, True),
                   ("2", True, True), (">", False, True)])
    names = ["Chiuten, John Ethan", "Dumpit, Theodore Martin III", "Estrella, Katrina Isabel S.",
             "Navato, Pete Andre", "Sanson, Miguel Joaquin"]
    pieces = []
    for i, n in enumerate(names):
        pieces.append(((" | " if i else "") + n, False, False))
        pieces.append(("?", True, True))
    rewrite(members, pieces)

    # Deliverables Breakdown: replace the template's example chart with MedVault's two charts.
    pic_par = doc.paragraphs[3]
    for r in list(pic_par.runs):
        r._element.getparent().remove(r._element)
    pic_par.alignment = WD_ALIGN_PARAGRAPH.CENTER
    pic_par.add_run().add_picture(trimmed(os.path.join(DIAG, "wbs_1.png")), width=Inches(8.9))
    note = doc.add_paragraph(style="normal")
    r = note.add_run("Highlighted items on the cover are for the group to fill in (class section, degree programs "
                     "and the matching superscript numbers).")
    r.font.size = Pt(9)
    r.italic = True
    brk = doc.add_paragraph(style="normal")
    brk.add_run().add_break(WD_BREAK.PAGE)
    head = doc.add_paragraph(style="normal")
    hr = head.add_run("Deliverables Breakdown (continued)")
    hr.bold = True
    hr.font.size = Pt(10.5)
    p2 = doc.add_paragraph(style="normal")
    p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p2.add_run().add_picture(trimmed(os.path.join(DIAG, "wbs_2.png")), width=Inches(8.0))
    doc.save(out)


if __name__ == "__main__":
    final_tpl, wbs_tpl = sys.argv[1], sys.argv[2]
    build_final(final_tpl, os.path.join(HERE, "MedVault_MCO3_Technical_Documentation.docx"))
    build_wbs(wbs_tpl, os.path.join(HERE, "MedVault_MCO3_WBS.docx"))
    print("wrote both documents")
