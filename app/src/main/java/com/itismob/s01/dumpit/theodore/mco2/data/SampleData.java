package com.itismob.s01.dumpit.theodore.mco2.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.itismob.s01.dumpit.theodore.mco2.model.AppNotification;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.Requirement;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.util.PasswordHasher;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Fills an empty database with SAMPLE accounts and cases so every screen has something
 * to show (the proposal forbids real patient data). Dates are relative to today, so
 * dashboards and reminders always look current. Same seed → same data on every phone.
 *
 * Demo logins (password for all: medvault123):
 *   resident  elara.deguzman@pgh.ph
 *   attending roberto.cruz@pgh.ph
 *   admin     admin@pgh.ph
 */
public final class SampleData {

    public static final String DEMO_PASSWORD = "medvault123";

    private static boolean checked = false;

    private SampleData() { }

    public static synchronized void ensureSeeded(Context context) {
        if (checked) return;
        SQLiteDatabase w = DbHelper.getInstance(context).getWritableDatabase();
        try (Cursor c = w.rawQuery("SELECT COUNT(*) FROM " + DbHelper.T_USERS, null)) {
            if (c.moveToFirst() && c.getInt(0) > 0) {
                checked = true;
                return;
            }
        }
        ReferenceRepository ref = new ReferenceRepository(context);
        w.beginTransaction();
        try {
            new Seeder(w, ref).run();
            w.setTransactionSuccessful();
        } finally {
            w.endTransaction();
        }
        checked = true;
    }

    // -----------------------------------------------------------------------------------

    private static final class Seeder {

        private static final String[] FIRST = {"Maria", "Jose", "Ana", "Mark", "Grace", "John", "Kristine",
                "Angelo", "Patricia", "Daniel", "Camille", "Ramon", "Liza", "Erwin", "Joy", "Nina",
                "Arnel", "Rose", "Cheska", "Dennis", "Mylene", "Jerome", "Aileen", "Ronald"};
        private static final String[] LAST = {"Santos", "Reyes", "Cruz", "Bautista", "Ocampo", "Garcia",
                "Mendoza", "Torres", "Castillo", "Flores", "Villanueva", "Ramos", "Aquino", "Dizon",
                "Pascual", "Salazar", "Navarro", "Manalo", "Domingo", "Soriano"};

        private static final String[] OB_DIAGNOSES = {
                "Pregnancy Uterine, Term, Cephalic, in Labor", "Pregnancy Uterine, Preterm, in Labor",
                "Pre-eclampsia with Severe Features", "Placenta Previa", "Cephalopelvic Disproportion",
                "Previous Cesarean Section", "Fetal Distress", "Breech Presentation"};
        private static final String[] GYN_DIAGNOSES = {"Myoma Uteri", "Adenomyosis", "Ovarian New Growth",
                "Endometrial Hyperplasia", "Cervical Intraepithelial Neoplasia", "Pelvic Organ Prolapse"};
        private static final String[] OB_INDICATIONS = {"Arrest of Cervical Dilatation",
                "Non-reassuring Fetal Status", "Malpresentation", "Previous Uterine Scar",
                "Maternal Request", "Prolonged Second Stage"};
        private static final String[] GYN_INDICATIONS = {"Symptomatic Myoma", "Abnormal Uterine Bleeding",
                "Suspected Malignancy", "Completion of Family", "Hemorrhage"};
        private static final String[] OB_OUTCOMES = {"Live Birth, Good Condition", "Live Birth, Good Condition",
                "Live Birth, Good Condition", "Live Birth, Admitted to NICU"};
        private static final String[] GYN_OUTCOMES = {"Benign — Leiomyoma", "Benign — Adenomyosis",
                "Benign — Mature Cystic Teratoma", "Benign — Endometriotic Cyst", "Malignant — Referred to Gyn Onco"};
        private static final String[] FLAG_REMARKS = {
                "Please complete the TPAL — it does not add up with the parity.",
                "Indication does not match the procedure. Kindly review.",
                "Add the histopathology result once released.",
                "Your role was Second Assist per the OR record, not Primary Surgeon.",
                "Anesthesia type is missing."};

        private final SQLiteDatabase w;
        private final ReferenceRepository ref;
        private final Random rnd = new Random(2026);
        private final LocalDate today = LocalDate.now();
        private final Map<String, String> categoryOf = new HashMap<>();
        private int caseSeq = 1;

        Seeder(SQLiteDatabase w, ReferenceRepository ref) {
            this.w = w;
            this.ref = ref;
            for (String p : ref.getProcedures()) categoryOf.put(p, ref.getProcedureCategory(p));
        }

        void run() {
            insertUser(admin());

            long cruz = insertUser(attending("Roberto", "Cruz", "Maternal-Fetal Medicine", 18,
                    "UP College of Medicine", "Philippine General Hospital; St. Luke's Medical Center"));
            long santos = insertUser(attending("Isabel", "Santos", "Gynecologic Oncology", 12,
                    "UST Faculty of Medicine and Surgery", "Philippine General Hospital"));
            long reyes = insertUser(attending("Miguel", "Reyes", "Reproductive Endocrinology and Infertility", 9,
                    "Ateneo School of Medicine and Public Health", "Philippine General Hospital; The Medical City"));

            long elara = seedResident("Elara", "De Guzman", 2, cruz, "UP College of Medicine", "Obstetrics");
            seedResident("Paolo", "Villanueva", 1, cruz, "UERM College of Medicine", "Obstetrics");
            seedResident("Andrea", "Mendoza", 3, cruz, "UST Faculty of Medicine and Surgery", "Gynecology");
            seedResident("Carlo", "Bautista", 4, cruz, "UP College of Medicine", "Gynecologic Oncology");
            seedResident("Bea", "Navarro", 1, santos, "FEU-NRMF Institute of Medicine", "Obstetrics");
            seedResident("Joaquin", "Lim", 2, santos, "De La Salle Medical and Health Sciences Institute", "Gynecology");
            seedResident("Sofia", "Ramos", 3, santos, "Ateneo School of Medicine and Public Health", "Gynecologic Oncology");
            seedResident("Gabriel", "Tan", 4, reyes, "Cebu Institute of Medicine", "Reproductive Endocrinology");
            seedResident("Katrina", "Aquino", 2, reyes, "St. Luke's College of Medicine", "Maternal-Fetal Medicine");
            seedResident("Rafael", "Garcia", 1, reyes, "UP College of Medicine", "Obstetrics");

            User inactive = resident("Luis", "Fernandez", 3, santos, "UERM College of Medicine", "Gynecology");
            inactive.setActive(false);
            insertUser(inactive);

            makeDemoCasesInteresting(elara, cruz);
        }

        // ---- users ----

        private User admin() {
            User u = new User(0, "admin@pgh.ph", DEMO_PASSWORD, User.ROLE_ADMIN, "Department", "Administrator");
            u.setSpecialty("Obstetrics and Gynecology");
            return u;
        }

        private User attending(String first, String last, String sub, int years, String school, String hospitals) {
            User u = new User(0, email(first, last), DEMO_PASSWORD, User.ROLE_ATTENDING, first, last);
            u.setSpecialty("Obstetrics and Gynecology");
            u.setSubSpecialty(sub);
            u.setYearsExperience(years);
            u.setMedicalSchool(school);
            u.setHospitalAffiliations(hospitals);
            u.setResidencyTraining("Philippine General Hospital — OB-GYN");
            u.setFellowshipTraining(sub + " Fellowship, Philippine General Hospital");
            u.setCertifications(new ArrayList<>(Arrays.asList(
                    "Diplomate, Philippine Board of Obstetrics and Gynecology",
                    "Fellow, Philippine Obstetrical and Gynecological Society",
                    "Advanced Cardiac Life Support")));
            return u;
        }

        private User resident(String first, String last, int year, long attendingId, String school, String rotation) {
            User u = new User(0, email(first, last), DEMO_PASSWORD, User.ROLE_RESIDENT, first, last);
            u.setSpecialty("Obstetrics and Gynecology");
            u.setYearLevel(year);
            u.setAttendingId(attendingId);
            u.setMedicalSchool(school);
            u.setRotation(rotation);
            u.setResidencyTraining("Philippine General Hospital — OB-GYN (ongoing)");
            u.setCertifications(new ArrayList<>(Arrays.asList("Basic Life Support", "Neonatal Resuscitation Program")));
            return u;
        }

        private long seedResident(String first, String last, int year, long attendingId, String school, String rotation) {
            long id = insertUser(resident(first, last, year, attendingId, school, rotation));
            int count = 18 + year * 8 + rnd.nextInt(9);
            for (int i = 0; i < count; i++) insertCase(randomCase(id, year, attendingId, rotation));
            return id;
        }

        private static String email(String first, String last) {
            return (first + "." + last.replace(" ", "")).toLowerCase(Locale.US) + "@pgh.ph";
        }

        private long insertUser(User u) {
            ContentValues cv = new ContentValues();
            cv.put("email", u.getEmail());
            cv.put("password", PasswordHasher.hash(u.getPassword()));
            cv.put("role", u.getRole());
            cv.put("first_name", u.getFirstName());
            cv.put("last_name", u.getLastName());
            cv.put("active", u.isActive() ? 1 : 0);
            cv.put("specialty", u.getSpecialty());
            cv.put("medical_school", u.getMedicalSchool());
            cv.put("residency_training", u.getResidencyTraining());
            cv.put("certifications", String.join("\n", u.getCertifications()));
            cv.put("year_level", u.getYearLevel());
            cv.put("attending_id", u.getAttendingId());
            cv.put("rotation", u.getRotation());
            cv.put("sub_specialty", u.getSubSpecialty());
            cv.put("years_experience", u.getYearsExperience());
            cv.put("hospital_affiliations", u.getHospitalAffiliations());
            cv.put("fellowship_training", u.getFellowshipTraining());
            return w.insert(DbHelper.T_USERS, null, cv);
        }

        // ---- cases ----

        private PatientCase randomCase(long residentId, int year, long attendingId, String rotation) {
            PatientCase c = new PatientCase();
            String procedure = pickProcedure(year);
            String category = categoryOf.get(procedure);
            boolean ob = PatientCase.CATEGORY_OB.equals(category);

            int daysAgo = 1 + rnd.nextInt(300);
            LocalDate opDate = today.minusDays(daysAgo);
            c.setCaseNumber(String.format(Locale.US, "%d-%05d", opDate.getYear(), caseSeq++));
            c.setResidentId(residentId);
            c.setPatientName(pick(FIRST) + " " + pick(LAST));
            c.setProcedure(procedure);
            c.setCategory(category);
            c.setProcedureDate(opDate.toString());
            c.setDateAdmitted(opDate.minusDays(rnd.nextInt(3)).toString());
            c.setDateDischarged(opDate.plusDays(1 + rnd.nextInt(4)).isAfter(today)
                    ? "" : opDate.plusDays(1 + rnd.nextInt(4)).toString());
            c.setRotation(rotation);
            c.setResidentRole(pickRole(year));
            c.setAnesthesia(ob ? pick(new String[]{"Spinal Anesthesia", "Spinal Anesthesia", "Epidural Anesthesia",
                    "Combined Spinal-Epidural"}) : pick(new String[]{"General Endotracheal Anesthesia",
                    "Spinal Anesthesia", "Combined Spinal-Epidural"}));
            if ("Normal Spontaneous Delivery".equals(procedure)) c.setAnesthesia(pick(new String[]{"Local Anesthesia", "None", "Epidural Anesthesia"}));
            if ("Dilatation and Curettage".equals(procedure) || "Hysteroscopy".equals(procedure)) c.setAnesthesia("Intravenous Sedation");

            if (ob) {
                c.setPatientAge(18 + rnd.nextInt(26));
                int g = 1 + rnd.nextInt(5);
                int parity = rnd.nextInt(g);
                int preterm = parity > 0 && rnd.nextInt(5) == 0 ? 1 : 0;
                c.setGravidity(g);
                c.setParity(parity);
                c.setTpal((parity - preterm) + "-" + preterm + "-" + (g - 1 - parity) + "-" + parity);
                c.setDiagnosis(obDiagnosis(procedure));
                c.setIndication(pick(OB_INDICATIONS));
                c.setOutcome(pick(OB_OUTCOMES));
            } else {
                c.setPatientAge(25 + rnd.nextInt(41));
                int g = rnd.nextInt(6);
                int parity = g == 0 ? 0 : rnd.nextInt(g + 1);
                c.setGravidity(g);
                c.setParity(parity);
                c.setTpal(parity + "-0-" + (g - parity) + "-" + parity);
                c.setDiagnosis(gynDiagnosis(procedure));
                c.setIndication(pick(GYN_INDICATIONS));
                c.setOutcome(gynOutcome(procedure));
            }

            // Recent cases are more likely pending; some recent logs are incomplete.
            boolean recent = daysAgo <= 30;
            int roll = rnd.nextInt(100);
            if (recent) {
                if (roll < 55) c.setStatus(PatientCase.STATUS_PENDING);
                else if (roll < 90) review(c, attendingId, PatientCase.STATUS_APPROVED, opDate);
                else review(c, attendingId, PatientCase.STATUS_FLAGGED, opDate);
                if (c.isPending() && rnd.nextInt(3) == 0) c.setOutcome("");
            } else {
                if (roll < 88) review(c, attendingId, PatientCase.STATUS_APPROVED, opDate);
                else if (roll < 95) review(c, attendingId, PatientCase.STATUS_FLAGGED, opDate);
                else c.setStatus(PatientCase.STATUS_PENDING);
            }
            long created = millis(opDate) + (8 + rnd.nextInt(10)) * 3_600_000L;
            c.setCreatedAt(created);
            c.setUpdatedAt(created);
            return c;
        }

        private void review(PatientCase c, long attendingId, String status, LocalDate opDate) {
            LocalDate reviewed = opDate.plusDays(1 + rnd.nextInt(7));
            if (reviewed.isAfter(today)) reviewed = today;
            c.setStatus(status);
            c.setReviewerId(attendingId);
            c.setDateReviewed(reviewed.toString());
            c.setComplexity(rnd.nextInt(10) < 7 ? PatientCase.COMPLEXITY_ROUTINE : PatientCase.COMPLEXITY_COMPLEX);
            c.setRemarks(PatientCase.STATUS_FLAGGED.equals(status) ? pick(FLAG_REMARKS)
                    : rnd.nextInt(4) == 0 ? "Well documented." : "");
        }

        private void insertCase(PatientCase c) {
            w.insert(DbHelper.T_CASES, null, CaseRepository.toValues(c));
            LocalDate reviewed = c.getDateReviewed().isEmpty() ? null : LocalDate.parse(c.getDateReviewed());
            // Notification history for the last 45 days.
            if (reviewed != null && !reviewed.isBefore(today.minusDays(45))) {
                boolean approved = c.isApproved();
                AppNotification n = new AppNotification(c.getResidentId(),
                        approved ? AppNotification.TYPE_APPROVED : AppNotification.TYPE_FLAGGED,
                        approved ? "Case approved" : "Case flagged for revision",
                        approved ? "Case " + c.getCaseNumber() + " (" + c.getProcedure() + ") was approved."
                                : "Case " + c.getCaseNumber() + " (" + c.getProcedure() + ") needs revision: " + c.getRemarks(),
                        c.getCaseNumber(), "", millis(reviewed) + 15 * 3_600_000L);
                n.setRead(reviewed.isBefore(today.minusDays(7)));
                insertNotification(n);
            }
            if (c.isPending() && c.getCreatedAt() > millis(today.minusDays(30))) {
                long attendingId = attendingOf(c.getResidentId());
                if (attendingId != 0) {
                    AppNotification n = new AppNotification(attendingId, AppNotification.TYPE_NEW_CASE,
                            "New case to review", residentName(c.getResidentId()) + " logged case "
                            + c.getCaseNumber() + " (" + c.getProcedure() + ").",
                            c.getCaseNumber(), "", c.getCreatedAt());
                    n.setRead(c.getCreatedAt() < millis(today.minusDays(5)));
                    insertNotification(n);
                }
            }
        }

        /** Make sure the demo resident shows every state: pending, incomplete, flagged. */
        private void makeDemoCasesInteresting(long residentId, long attendingId) {
            List<String> latest = new ArrayList<>();
            try (Cursor c = w.query(DbHelper.T_CASES, new String[]{"case_number"}, "resident_id=?",
                    new String[]{String.valueOf(residentId)}, null, null, "procedure_date DESC", "4")) {
                while (c.moveToNext()) latest.add(c.getString(0));
            }
            if (latest.size() < 4) return;
            // The three cases changed below get new statuses, so drop the history generated
            // for their old status (an "approved" notice for a case that is now pending).
            for (int i = 0; i < 3; i++) {
                w.delete(DbHelper.T_NOTIFS, "case_number=?", new String[]{latest.get(i)});
            }
            ContentValues incomplete = new ContentValues();
            incomplete.put("status", PatientCase.STATUS_PENDING);
            incomplete.put("outcome", "");
            incomplete.put("date_discharged", "");
            incomplete.put("complexity", "");
            incomplete.put("reviewer_id", 0);
            incomplete.put("date_reviewed", "");
            w.update(DbHelper.T_CASES, incomplete, "case_number=?", new String[]{latest.get(0)});

            ContentValues flagged = new ContentValues();
            flagged.put("status", PatientCase.STATUS_FLAGGED);
            flagged.put("complexity", PatientCase.COMPLEXITY_ROUTINE);
            flagged.put("remarks", FLAG_REMARKS[0]);
            flagged.put("reviewer_id", attendingId);
            flagged.put("date_reviewed", today.minusDays(1).toString());
            w.update(DbHelper.T_CASES, flagged, "case_number=?", new String[]{latest.get(1)});
            AppNotification n = new AppNotification(residentId, AppNotification.TYPE_FLAGGED,
                    "Case flagged for revision", "Case " + latest.get(1) + " needs revision: " + FLAG_REMARKS[0],
                    latest.get(1), "", System.currentTimeMillis() - 20 * 3_600_000L);
            insertNotification(n);

            ContentValues pending = new ContentValues();
            pending.put("status", PatientCase.STATUS_PENDING);
            pending.put("complexity", "");
            pending.put("reviewer_id", 0);
            pending.put("date_reviewed", "");
            pending.put("remarks", "");
            w.update(DbHelper.T_CASES, pending, "case_number=?", new String[]{latest.get(2)});

            // The attending demo account gets fresh, unread "to review" items for those cases.
            long now = System.currentTimeMillis();
            String[] toReview = {latest.get(0), latest.get(2)};
            long[] ago = {2 * 3_600_000L, 26 * 3_600_000L};
            for (int i = 0; i < toReview.length; i++) {
                insertNotification(new AppNotification(attendingId, AppNotification.TYPE_NEW_CASE,
                        "New case to review", residentName(residentId) + " logged case " + toReview[i]
                        + " (" + procedureOf(toReview[i]) + ").", toReview[i], "", now - ago[i]));
            }
        }

        private String procedureOf(String caseNumber) {
            try (Cursor c = w.query(DbHelper.T_CASES, new String[]{"procedure_name"}, "case_number=?",
                    new String[]{caseNumber}, null, null, null)) {
                return c.moveToFirst() ? c.getString(0) : "";
            }
        }

        private void insertNotification(AppNotification n) {
            ContentValues cv = new ContentValues();
            cv.put("user_id", n.getUserId());
            cv.put("type", n.getType());
            cv.put("title", n.getTitle());
            cv.put("message", n.getMessage());
            cv.put("case_number", n.getCaseNumber());
            cv.put("dedup_key", n.getDedupKey());
            cv.put("created_at", n.getCreatedAt());
            cv.put("is_read", n.isRead() ? 1 : 0);
            cv.put("is_pushed", 1);   // sample history: never posted to the phone
            w.insert(DbHelper.T_NOTIFS, null, cv);
        }

        // ---- picking ----

        private String pickProcedure(int year) {
            // 60%: a procedure from this or an earlier year's board minimums, so progress bars move.
            if (rnd.nextInt(10) < 6) {
                List<String> pool = new ArrayList<>();
                for (int y = 1; y <= year; y++) {
                    for (Requirement r : ref.getRequirements(y)) pool.add(r.getProcedure());
                }
                if (!pool.isEmpty()) return pool.get(rnd.nextInt(pool.size()));
            }
            List<String> all = ref.getProcedures();
            return all.get(rnd.nextInt(all.size()));
        }

        private String pickRole(int year) {
            int r = rnd.nextInt(10);
            switch (year) {
                case 1: return r < 1 ? "Primary Surgeon" : r < 4 ? "First Assist" : r < 8 ? "Second Assist" : "Observer";
                case 2: return r < 3 ? "Primary Surgeon" : r < 7 ? "First Assist" : r < 9 ? "Second Assist" : "Observer";
                case 3: return r < 6 ? "Primary Surgeon" : r < 9 ? "First Assist" : "Second Assist";
                default: return r < 8 ? "Primary Surgeon" : "First Assist";
            }
        }

        private String obDiagnosis(String procedure) {
            if ("Repeat Cesarean Section".equals(procedure)) return "Previous Cesarean Section";
            if ("Cervical Cerclage".equals(procedure)) return "Cervical Insufficiency";
            return pick(OB_DIAGNOSES);
        }

        private String gynDiagnosis(String procedure) {
            if ("Dilatation and Curettage".equals(procedure)) return "Incomplete Abortion";
            if ("Salpingectomy".equals(procedure)) return "Ectopic Pregnancy, Ruptured";
            if ("Vaginal Hysterectomy".equals(procedure)) return "Pelvic Organ Prolapse";
            if ("Staging Laparotomy".equals(procedure)) return "Ovarian New Growth";
            return pick(GYN_DIAGNOSES);
        }

        private String gynOutcome(String procedure) {
            if ("Dilatation and Curettage".equals(procedure) || "Salpingectomy".equals(procedure)) {
                return "Products of Conception";
            }
            if ("Staging Laparotomy".equals(procedure)) return "Malignant — Referred to Gyn Onco";
            return pick(GYN_OUTCOMES);
        }

        private long attendingOf(long residentId) {
            try (Cursor c = w.query(DbHelper.T_USERS, new String[]{"attending_id"}, "id=?",
                    new String[]{String.valueOf(residentId)}, null, null, null)) {
                return c.moveToFirst() ? c.getLong(0) : 0;
            }
        }

        private String residentName(long residentId) {
            try (Cursor c = w.query(DbHelper.T_USERS, new String[]{"first_name", "last_name"}, "id=?",
                    new String[]{String.valueOf(residentId)}, null, null, null)) {
                return c.moveToFirst() ? "Dr. " + c.getString(0) + " " + c.getString(1) : "A resident";
            }
        }

        private String pick(String[] arr) { return arr[rnd.nextInt(arr.length)]; }

        private static long millis(LocalDate d) {
            return d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        }
    }
}
