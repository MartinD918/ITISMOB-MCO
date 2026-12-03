"""Draws the Work Breakdown Structure charts (two pages) in the style of the course template.

Run:  python3 docs/mco3/diagrams/make_wbs.py   → wbs_1.svg, wbs_2.svg (render to PNG with a browser)
Doers follow the group's task sheet and git history; documentation follows the group's MCO3 section poll.
"""
import html
import os

OUT = os.path.dirname(os.path.abspath(__file__))
FONT = "font-family='Helvetica Neue, Helvetica, Arial, sans-serif'"
BLUE, BLUE_EDGE, GREY_TOP, LINE = "#C9DCF2", "#7FA3CC", "#EBEBEB", "#555555"

PAGE_1 = [
    ("Log-In & Accounts", [("Log-In screen", "Chiuten"), ("Admin – Add Account\n(was Registration)", "Chiuten"),
                           ("User management,\nedit user, deactivate", "Sanson")]),
    ("Universal Task Bar\n& Foundation", [("Bottom task bar per role", "Sanson"),
                                           ("SQLite data layer,\nsample data", "Sanson"),
                                           ("Theme, shared case list,\nstatus badges", "Sanson")]),
    ("Profile", [("Profile page", "Navato"), ("Edit profile,\ncertifications, photo", "Navato"),
                 ("Change password", "Navato")]),
    ("Resident Dashboard", [("Case count + charts\n(procedure, role,\ncomplexity, monthly)", "Dumpit"),
                            ("Requirements progress,\nevaluation countdown", "Dumpit"),
                            ("Pending / for-revision\nlists", "Dumpit")]),
    ("Patient Case Log", [("List of case logs\n(My Cases)", "Dumpit"), ("New log + case\nownership lock", "Estrella"),
                          ("Case details, edit,\nedit history", "Estrella")]),
    ("Cloud Sync\n(Firebase)", [("Firebase sign-in\n(Authentication)", "Dumpit"),
                                 ("Firestore sync of\ncases + profiles", "Dumpit"),
                                 ("Admin creates Firebase\naccounts, sync alerts", "Dumpit"),
                                 ("Auto-generated\ncase numbers", "Dumpit")]),
]
PAGE_2 = [
    ("Search & Filter", [("Resident – case search\n& filter", "Dumpit"), ("Resident – search results", "Navato"),
                         ("Attending – case search,\nfilter + results", "Estrella"),
                         ("Attending – resident\nsearch + results", "Sanson")]),
    ("Attending Tools", [("Attending dashboard\n(tiles, charts, workload)", "Estrella"),
                         ("Resident list +\nresident detail", "Navato"),
                         ("Attending review\n(tag, approve / flag)", "Chiuten")]),
    ("Notifications\n& Reminders", [("In-app notifications\npage", "Sanson"),
                                     ("Reminder rules\n(incomplete, evaluation)", "Sanson"),
                                     ("Phone notifications\n+ daily alarm", "Sanson")]),
    ("Export Case Summary", [("Filters + live preview", "Sanson"), ("PDF export", "Sanson"),
                             ("CSV export", "Sanson")]),
    ("Testing & QA", [("Emulator QA pass\n+ bug fixes", "Sanson"),
                      ("Password hashing\n(PBKDF2)", "Sanson"),
                      ("Unit tests\n(119 tests)", "Sanson, Dumpit")]),
    ("Documentation\n& Demo", [("Overview of\nthe Project", "Estrella"),
                                ("User-Interface", "Chiuten"),
                                ("Architecture Overview", "Dumpit"),
                                ("Codebase Overview", "Sanson"),
                                ("Database Schema", "Navato"),
                                ("Demo video", "All members")]),
]


def text(x, y, s, size, weight="normal", anchor="middle"):
    lines = s.split("\n")
    y0 = y - (len(lines) - 1) * size * 0.6
    return "".join(f"<text x='{x}' y='{y0 + i * size * 1.2:.1f}' font-size='{size}' font-weight='{weight}' "
                   f"text-anchor='{anchor}' dominant-baseline='middle' fill='#111'>{html.escape(l)}</text>"
                   for i, l in enumerate(lines))


def chart(features, page):
    most = max(len(t) for _, t in features)
    W, H = 1900, 300 + most * 140
    col_w, gap = 290, 22
    total = len(features) * col_w + (len(features) - 1) * gap
    x0 = (W - total) / 2
    b = f"<rect width='{W}' height='{H}' fill='white'/>"
    # top node
    b += f"<rect x='{W / 2 - 200}' y='20' width='400' height='76' rx='14' fill='{GREY_TOP}' stroke='#999' stroke-width='1.5'/>"
    b += text(W / 2, 46, "MedVault", 30, "bold") + text(W / 2, 78, f"Work breakdown — part {page} of 2", 15)
    bus_y = 130
    b += f"<line x1='{W / 2}' y1='96' x2='{W / 2}' y2='{bus_y}' stroke='{LINE}' stroke-width='2'/>"
    centers = [x0 + i * (col_w + gap) + col_w / 2 for i in range(len(features))]
    b += f"<line x1='{centers[0]}' y1='{bus_y}' x2='{centers[-1]}' y2='{bus_y}' stroke='{LINE}' stroke-width='2'/>"
    for i, (name, tasks) in enumerate(features):
        cx = centers[i]
        x = cx - col_w / 2
        b += f"<line x1='{cx}' y1='{bus_y}' x2='{cx}' y2='150' stroke='{LINE}' stroke-width='2'/>"
        b += f"<rect x='{x}' y='150' width='{col_w}' height='86' rx='14' fill='{BLUE}' stroke='{BLUE_EDGE}' stroke-width='1.5'/>"
        b += text(cx, 193, name, 21, "bold")
        y = 270
        prev_bottom = 236
        for task, doer in tasks:
            h = 118 if task.count("\n") >= 2 else 104
            b += f"<line x1='{x + 30}' y1='{prev_bottom}' x2='{x + 30}' y2='{y}' stroke='{LINE}' stroke-width='1.6'/>"
            b += f"<rect x='{x}' y='{y}' width='{col_w - 40}' height='{h}' rx='12' fill='white' stroke='#888' stroke-width='1.4'/>"
            b += text(x + (col_w - 40) / 2, y + h / 2 - 8, task, 16.5)
            # name tag (template: blue flag on the lower right of each sub-task)
            tw = max(96, 12 * len(doer) + 22)
            tx, ty = x + col_w - tw, y + h - 26
            b += f"<path d='M{tx},{ty} h{tw} v38 q-{tw / 4},-8 -{tw / 2},0 t-{tw / 2},0 z' fill='{BLUE}' stroke='{BLUE_EDGE}' stroke-width='1'/>"
            b += text(tx + tw / 2, ty + 17, doer, 14.5, "bold")
            prev_bottom = y + h
            y += h + 36
    return (f"<svg xmlns='http://www.w3.org/2000/svg' width='{W}' height='{H}' viewBox='0 0 {W} {H}' {FONT}>{b}</svg>")


if __name__ == "__main__":
    for i, feats in enumerate([PAGE_1, PAGE_2], start=1):
        with open(os.path.join(OUT, f"wbs_{i}.svg"), "w") as f:
            f.write(chart(feats, i))
        print(f"wrote wbs_{i}.svg")
