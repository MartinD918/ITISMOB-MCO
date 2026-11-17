"""Draws the MCO3 documentation diagrams as SVG (use case, architecture, database).

Run:  python3 docs/mco3/diagrams/make_diagrams.py
Then render each SVG to PNG with any browser (the docs use headless Chrome screenshots).
"""
import math
import os

OUT = os.path.dirname(os.path.abspath(__file__))
TEAL, TEAL_DARK, TEAL_LIGHT = "#0E8C73", "#0A6B58", "#E3F4EF"
TURQ_LIGHT, RED_LIGHT, GREY = "#E0F2F6", "#FBE7E7", "#5B6B68"
FONT = "font-family='Helvetica Neue, Helvetica, Arial, sans-serif'"


def svg(w, h, body):
    return (f"<svg xmlns='http://www.w3.org/2000/svg' width='{w}' height='{h}' viewBox='0 0 {w} {h}' {FONT}>"
            "<defs>"
            "<marker id='open' viewBox='0 0 10 10' refX='10' refY='5' markerWidth='9' markerHeight='9' orient='auto-start-reverse'>"
            f"<path d='M0,0 L10,5 L0,10' fill='none' stroke='{GREY}' stroke-width='1.5'/></marker>"
            "<marker id='tri' viewBox='0 0 12 12' refX='12' refY='6' markerWidth='14' markerHeight='14' orient='auto'>"
            f"<path d='M0,0 L12,6 L0,12 Z' fill='white' stroke='{GREY}' stroke-width='1.3'/></marker>"
            "<marker id='solid' viewBox='0 0 10 10' refX='10' refY='5' markerWidth='8' markerHeight='8' orient='auto'>"
            f"<path d='M0,0 L10,5 L0,10 Z' fill='{GREY}'/></marker>"
            "</defs>"
            f"<rect width='{w}' height='{h}' fill='white'/>{body}</svg>")


def text(x, y, s, size=15, weight="normal", anchor="middle", fill="#1D2B28", style=""):
    lines = s.split("\n")
    out = ""
    y0 = y - (len(lines) - 1) * size * 0.6
    for i, line in enumerate(lines):
        out += (f"<text x='{x}' y='{y0 + i * size * 1.2:.1f}' font-size='{size}' font-weight='{weight}' "
                f"text-anchor='{anchor}' dominant-baseline='middle' fill='{fill}' {style}>{line}</text>")
    return out


# ---------------------------------------------------------------- use case
RX, RY = 118, 33


def ellipse_edge(cx, cy, tx, ty):
    """Point on the ellipse (cx, cy) boundary toward (tx, ty)."""
    a = math.atan2(ty - cy, tx - cx)
    k = 1 / math.sqrt((math.cos(a) / RX) ** 2 + (math.sin(a) / RY) ** 2)
    return cx + k * math.cos(a), cy + k * math.sin(a)


def actor(x, y, name):
    s = (f"<circle cx='{x}' cy='{y - 42}' r='14' fill='white' stroke='#1D2B28' stroke-width='2'/>"
         f"<line x1='{x}' y1='{y - 28}' x2='{x}' y2='{y + 10}' stroke='#1D2B28' stroke-width='2'/>"
         f"<line x1='{x - 22}' y1='{y - 14}' x2='{x + 22}' y2='{y - 14}' stroke='#1D2B28' stroke-width='2'/>"
         f"<line x1='{x}' y1='{y + 10}' x2='{x - 16}' y2='{y + 38}' stroke='#1D2B28' stroke-width='2'/>"
         f"<line x1='{x}' y1='{y + 10}' x2='{x + 16}' y2='{y + 38}' stroke='#1D2B28' stroke-width='2'/>")
    return s + text(x, y + 60, name, 15, "bold")


def use_case(cx, cy, label, fill=TEAL_LIGHT):
    return (f"<ellipse cx='{cx}' cy='{cy}' rx='{RX}' ry='{RY}' fill='{fill}' stroke='{TEAL}' stroke-width='1.6'/>"
            + text(cx, cy, label, 13.5))


def assoc(ax, ay, cx, cy):
    ex, ey = ellipse_edge(cx, cy, ax, ay)
    return f"<line x1='{ax}' y1='{ay}' x2='{ex:.1f}' y2='{ey:.1f}' stroke='{GREY}' stroke-width='1.4'/>"


def dashed(c1, c2, label):
    (x1, y1), (x2, y2) = c1, c2
    sx, sy = ellipse_edge(x1, y1, x2, y2)
    ex, ey = ellipse_edge(x2, y2, x1, y1)
    mx, my = (sx + ex) / 2, (sy + ey) / 2
    return (f"<line x1='{sx:.1f}' y1='{sy:.1f}' x2='{ex:.1f}' y2='{ey:.1f}' stroke='{GREY}' stroke-width='1.4' "
            f"stroke-dasharray='6 5' marker-end='url(#open)'/>"
            + f"<rect x='{mx - 42}' y='{my - 11}' width='84' height='20' fill='white'/>"
            + text(mx, my, label, 12, fill=GREY, style="font-style='italic'"))


def use_case_diagram():
    W, H = 1440, 1215
    b = ""
    b += f"<rect x='200' y='40' width='1040' height='930' rx='18' fill='#FAFDFC' stroke='{TEAL_DARK}' stroke-width='2'/>"
    b += text(720, 70, "MedVault (Android app)", 20, "bold", fill=TEAL_DARK)

    res = [(390, 140, "Log patient case"), (390, 230, "Edit case log\n(pending / for revision)"),
           (390, 320, "View my cases\nand case details"), (390, 410, "Search and filter\nmy cases"),
           (390, 500, "View my dashboard\nand requirements")]
    att = [(1050, 140, "Review case: tag\nroutine / complex,\napprove or flag"), (1050, 230, "View my residents\nand their progress"),
           (1050, 320, "Search residents\n(name, year, school)"), (1050, 410, "Search and filter\ncases (all residents)"),
           (1050, 500, "View attending\ndashboard + workload")]
    adm = [(1050, 610, "Add account\n(assign role)"), (1050, 690, "Edit role, year level,\nsupervising attending"),
           (1050, 770, "Deactivate / reactivate\naccount"), (1050, 850, "View department\noverview")]
    shared = [(330, 905, "Log in / log out"), (570, 905, "Edit profile,\nchange password"),
              (810, 905, "View notifications"), (1050, 935, "Export case summary\n(PDF / CSV)")]
    inc_own = (720, 140, "Check case\nownership lock")
    inc_note = (720, 320, "Notify user\n(in-app + phone)")
    reminder = (390, 650, "Generate daily\nreminders")

    # actors
    resident, attending, admin = (95, 320), (1345, 320), (1345, 730)
    clock, user = (95, 650), (720, 1085)
    for (x, y, _l) in res:
        b += assoc(resident[0] + 25, resident[1] - 14, x, y)
    for (x, y, _l) in att:
        b += assoc(attending[0] - 25, attending[1] - 14, x, y)
    for (x, y, _l) in adm:
        b += assoc(admin[0] - 25, admin[1] - 14, x, y)
    b += assoc(clock[0] + 25, clock[1] - 14, reminder[0], reminder[1])
    for (x, y, _l) in shared:
        b += assoc(user[0], user[1] - 58, x, y)

    for (x, y, l) in res + att + adm + shared:
        b += use_case(x, y, l)
    b += use_case(*inc_own, fill=TURQ_LIGHT)
    b += use_case(*inc_note, fill=TURQ_LIGHT)
    b += use_case(*reminder, fill=TURQ_LIGHT)
    b += dashed(res[0][:2], inc_own[:2], "«include»")
    b += dashed(att[0][:2], inc_note[:2], "«include»")
    b += dashed(reminder[:2], inc_note[:2], "«include»")

    b += actor(*resident, "Resident")
    b += actor(*attending, "Attending")
    b += actor(*admin, "Admin")
    b += actor(*clock, "System clock\n(daily 8:00 alarm)")
    b += actor(*user, "Any signed-in user")
    # generalisation: Resident / Attending / Admin are kinds of user
    p = f"fill='none' stroke='{GREY}' stroke-width='1.4' marker-end='url(#tri)'"
    b += f"<polyline points='60,330 40,330 40,1075 690,1075' {p}/>"
    b += f"<polyline points='1380,330 1410,330 1410,1060 750,1060' {p}/>"
    b += f"<polyline points='1375,745 1390,745 1390,1090 750,1090' {p}/>"
    b += text(220, 1190, "Lines with a hollow triangle: Resident, Attending and Admin are each a kind of signed-in user, "
                         "so all three can use the four use cases in the bottom row.", 13, anchor="start", fill=GREY)
    return svg(W, H, b)


# ---------------------------------------------------------------- architecture
def box(x, y, w, h, title, items=(), fill=TEAL_LIGHT, stroke=TEAL, title_size=16, item_size=13):
    s = f"<rect x='{x}' y='{y}' width='{w}' height='{h}' rx='10' fill='{fill}' stroke='{stroke}' stroke-width='1.6'/>"
    s += text(x + w / 2, y + 22, title, title_size, "bold", fill=TEAL_DARK)
    for i, it in enumerate(items):
        s += text(x + 14, y + 50 + i * 20, it, item_size, anchor="start")
    return s


def arrow(x1, y1, x2, y2, label=""):
    s = f"<line x1='{x1}' y1='{y1}' x2='{x2}' y2='{y2}' stroke='{GREY}' stroke-width='1.8' marker-end='url(#solid)'/>"
    if label:
        s += text((x1 + x2) / 2 + 8, (y1 + y2) / 2, label, 12.5, anchor="start", fill=GREY,
                  style="font-style='italic'")
    return s


def architecture_diagram():
    W, H = 1440, 1010
    b = text(720, 34, "MedVault — system architecture (everything runs on the phone; no backend server)", 19, "bold",
             fill=TEAL_DARK)
    # presentation
    b += f"<rect x='30' y='60' width='1090' height='330' rx='14' fill='#FAFDFC' stroke='{TEAL_DARK}' stroke-width='2'/>"
    b += text(575, 84, "Presentation layer — Activities, Fragments, XML layouts (ui/)", 17, "bold", fill=TEAL_DARK)
    b += box(50, 105, 250, 120, "Entry", ["LoginActivity", "MainActivity + Universal", "Task Bar (bottom tabs", "per role)"])
    b += box(320, 105, 250, 270, "Resident", ["ResidentDashboardFragment", "CaseListFragment (My Cases)",
                                              "CaseFormActivity (new/edit)", "CaseDetailActivity",
                                              "  (+ edit history)", "CaseSearchActivity",
                                              "  (resident filters)"])
    b += box(590, 105, 250, 270, "Attending", ["AttendingDashboardFragment", "ResidentListFragment",
                                               "ResidentDetailActivity", "ReviewQueueFragment",
                                               "CaseReviewActivity", "ResidentSearchActivity",
                                               "CaseSearchActivity", "  (attending filters)"])
    b += box(860, 105, 240, 165, "Admin", ["AdminDashboardFragment", "UserManagementFragment",
                                           "AddAccountActivity", "EditUserActivity"])
    b += box(50, 240, 250, 135, "Shared by all roles", ["ProfileFragment,", "EditProfileActivity",
                                                         "NotificationsFragment", "ExportSummaryActivity"])
    b += box(860, 285, 240, 90, "Common UI", ["CaseAdapter, StatusBadge,", "UiUtils, ChartStyle"],
             fill=TURQ_LIGHT)
    # logic
    b += box(150, 440, 970, 120, "Logic helpers — plain Java in util/ (no Android code, covered by JUnit tests)", [
        "CaseStats · CaseFilter · CaseValidator · CaseDiff · CaseSummary · ChartBuckets · ProgressSummary · WorkloadStats",
        "ResidentSearch · UserFilter · AccountValidator · ReviewValidator · NotificationRules · PushRules · ExportRange · CsvExporter",
        "DateUtils · NameUtils · RelativeTime"], fill="white", item_size=12.2)
    # data
    b += box(30, 610, 1090, 120, "Data layer — repositories in data/ (screens never write SQL)", [
        "UserRepository (accounts, roles, supervision)   ·   CaseRepository (cases, review, edit history)",
        "NotificationRepository (in-app list, read / posted flags)   ·   ReferenceRepository (dropdowns, board minimums)",
        "SessionManager (who is signed in)   ·   SampleData (seeds demo users and ~400 cases on first launch)"],
        fill="white", item_size=13.5)
    # storage
    b += box(30, 780, 520, 150, "SQLite database  medvault.db (DbHelper)", [
        "users · cases · case_edits · notifications",
        "reference_items · requirements",
        "Patient names stay in this file only."], fill=TEAL_LIGHT)
    b += box(570, 780, 260, 150, "SharedPreferences", ["medvault_session:", "user id, role, last email"],
             fill=TEAL_LIGHT)
    b += box(850, 780, 270, 150, "App assets", ["reference_lists.json", "(dropdown lists, board", "minimums, evaluation dates)"],
             fill=TEAL_LIGHT)
    # platform services
    b += f"<rect x='1150' y='60' width='265' height='870' rx='14' fill='#FFF8F0' stroke='#C98A2B' stroke-width='2'/>"
    b += text(1282, 84, "Android platform", 17, "bold", fill="#8A5A12")
    svc = [("NotificationManager", "phone notifications\n(channel “Reminders\nand reviews”)"),
           ("AlarmManager", "daily 8:00 reminder\ncheck (ReminderAlarm)"),
           ("BOOT_COMPLETED", "re-arms the alarm\nafter a restart"),
           ("PdfDocument +\nFileProvider", "builds the PDF / CSV\nand shares it"),
           ("Share sheet", "send export to email,\nDrive, print…"),
           ("Photo picker", "profile picture"),
           ("MPAndroidChart", "bar, line and pie\ncharts (library)")]
    for i, (t, d) in enumerate(svc):
        y = 105 + i * 118
        b += f"<rect x='1165' y='{y}' width='235' height='104' rx='9' fill='white' stroke='#C98A2B' stroke-width='1.2'/>"
        b += text(1282, y + 26, t, 14, "bold", fill="#8A5A12")
        b += text(1282, y + 68, d, 12.5, fill=GREY)
    # arrows
    b += arrow(635, 390, 635, 438, "uses helpers (counting, filtering, validation, export text)")
    b += arrow(75, 390, 75, 608)
    b += text(88, 585, "reads / writes through repositories", 12.5, anchor="start", fill=GREY,
              style="font-style='italic'")
    b += arrow(290, 730, 290, 778)
    b += arrow(700, 730, 700, 778)
    b += arrow(985, 730, 985, 778)
    b += arrow(1120, 225, 1163, 225)
    b += text(30, 975, "Flow: a screen calls a repository (and util/ helpers for any counting, filtering or validation); "
                       "the repository reads or writes SQLite. Reminders come from NotificationRules, are saved by "
                       "NotificationRepository,", 13, anchor="start", fill=GREY)
    b += text(30, 995, "and are posted to the phone by PhoneNotifier when the app opens or when the daily alarm fires.",
              13, anchor="start", fill=GREY)
    return svg(W, H, b)


# ---------------------------------------------------------------- database
def table(x, y, name, cols, w=300):
    h = 36 + 22 * len(cols) + 8
    s = f"<rect x='{x}' y='{y}' width='{w}' height='{h}' rx='8' fill='white' stroke='{TEAL}' stroke-width='1.6'/>"
    s += f"<path d='M{x},{y + 8} a8,8 0 0 1 8,-8 h{w - 16} a8,8 0 0 1 8,8 v28 h-{w} z' fill='{TEAL}'/>"
    s += text(x + w / 2, y + 19, name, 15.5, "bold", fill="white")
    for i, (c, t, k) in enumerate(cols):
        cy = y + 48 + i * 22
        weight = "bold" if k == "PK" else "normal"
        s += text(x + 12, cy, c, 13, weight, anchor="start")
        s += text(x + w - 12, cy, t + (f"  {k}" if k else ""), 12, anchor="end", fill=GREY)
    return s, h


def database_diagram():
    W, H = 1440, 900
    b = text(720, 30, "MedVault — SQLite tables (medvault.db, version 3)", 19, "bold", fill=TEAL_DARK)
    users = [("id", "INTEGER", "PK"), ("email", "TEXT", "UNIQUE"), ("password", "TEXT", "hash"), ("role", "TEXT", ""),
             ("first_name, last_name", "TEXT", ""), ("active", "INTEGER", ""), ("year_level", "INTEGER", ""),
             ("attending_id", "INTEGER", "FK"), ("rotation, sub_specialty", "TEXT", ""),
             ("specialty, medical_school", "TEXT", ""), ("residency_training", "TEXT", ""),
             ("fellowship_training", "TEXT", ""), ("years_experience", "INTEGER", ""),
             ("hospital_affiliations", "TEXT", ""), ("certifications, photo_uri", "TEXT", "")]
    cases = [("case_number", "TEXT", "PK"), ("resident_id", "INTEGER", "FK"), ("patient_name", "TEXT", "private"),
             ("patient_age, gravidity, parity", "INTEGER", ""), ("tpal", "TEXT", ""), ("category", "TEXT", ""),
             ("date_admitted, date_discharged", "TEXT", ""), ("diagnosis, indication", "TEXT", ""),
             ("procedure_name, procedure_date", "TEXT", ""), ("anesthesia, outcome", "TEXT", ""),
             ("resident_role, rotation", "TEXT", ""), ("status", "TEXT", ""), ("complexity, remarks", "TEXT", ""),
             ("reviewer_id", "INTEGER", "FK"), ("date_reviewed", "TEXT", ""), ("created_at, updated_at", "INTEGER", "")]
    edits = [("id", "INTEGER", "PK"), ("case_number", "TEXT", "FK"), ("field", "TEXT", ""), ("old_value", "TEXT", ""),
             ("new_value", "TEXT", ""), ("edited_at", "INTEGER", ""), ("editor_id", "INTEGER", "FK")]
    notifs = [("id", "INTEGER", "PK"), ("user_id", "INTEGER", "FK"), ("type", "TEXT", ""), ("title, message", "TEXT", ""),
              ("case_number", "TEXT", "FK?"), ("dedup_key", "TEXT", ""), ("created_at", "INTEGER", ""),
              ("is_read", "INTEGER", ""), ("is_pushed", "INTEGER", "")]
    ref = [("id", "INTEGER", "PK"), ("list_name", "TEXT", ""), ("value", "TEXT", ""), ("extra", "TEXT", ""),
           ("position", "INTEGER", "")]
    req = [("id", "INTEGER", "PK"), ("year_level", "INTEGER", ""), ("procedure_name", "TEXT", ""),
           ("minimum", "INTEGER", "")]
    s1, hu = table(40, 70, "users", users, 340)
    s2, hc = table(560, 70, "cases", cases, 380)
    s3, he = table(1080, 70, "case_edits", edits, 320)
    s4, hn = table(1080, 330, "notifications", notifs, 320)
    s5, hr = table(40, 520, "reference_items", ref, 340)
    s6, hq = table(560, 520, "requirements", req, 380)
    b += s1 + s2 + s3 + s4 + s5 + s6

    def rel(points, label, lx, ly):
        return (f"<polyline points='{points}' fill='none' stroke='{GREY}' stroke-width='1.6' marker-end='url(#solid)'/>"
                + text(lx, ly, label, 12.5, fill=GREY, anchor="start", style="font-style='italic'"))
    b += rel("560,140 380,140", "resident_id → users.id", 392, 128)
    b += rel("560,404 470,404 470,230 380,230", "reviewer_id → users.id", 392, 218)
    b += rel("40,272 18,272 18,92 40,92", "attending_id → users.id", 46, 58)
    b += rel("1080,140 1045,140 1045,118 940,118", "case_number → cases", 948, 104)
    b += rel("1080,250 1010,250 1010,60 210,60 210,70", "editor_id → users.id", 700, 50)
    b += rel("1080,400 1066,400 1066,500 300,500 300,422", "user_id → users.id", 700, 490)
    b += rel("1080,466 940,466", "case_number →\ncases (optional)", 946, 492)
    b += f"<line x1='380' y1='560' x2='560' y2='560' stroke='{GREY}' stroke-width='1.4' stroke-dasharray='6 5'/>"
    b += text(390, 548, "procedure names match", 12.5, fill=GREY, anchor="start", style="font-style='italic'")
    b += text(40, 700, "Notes", 15, "bold", anchor="start", fill=TEAL_DARK)
    notes = ["• SQLite does not enforce these links (no FOREIGN KEY clauses); the repositories keep them consistent.",
             "• cases.patient_name is shown only to the resident who owns the case; it is never exported, put in a "
             "notification or written to case_edits (stored as “(private)”).",
             "• reference_items and requirements are copied from assets/reference_lists.json on first run.",
             "• Indexes: idx_cases_resident (cases.resident_id), idx_notifs_user (notifications.user_id).",
             "• The signed-in user is kept in SharedPreferences (medvault_session), not in a table."]
    for i, n in enumerate(notes):
        b += text(40, 728 + i * 24, n, 13.5, anchor="start")
    return svg(W, H, b)


if __name__ == "__main__":
    for name, fn in [("use_case", use_case_diagram), ("architecture", architecture_diagram),
                     ("database", database_diagram)]:
        with open(os.path.join(OUT, name + ".svg"), "w") as f:
            f.write(fn())
        print("wrote", name + ".svg")
