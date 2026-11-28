package com.itismob.s01.dumpit.theodore.mco2.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.itismob.s01.dumpit.theodore.mco2.util.PasswordHasher;

/**
 * The on-device SQLite database. Every screen goes through a repository
 * (UserRepository, CaseRepository, ...) instead of using this class directly.
 * SQLite is the on-device cache for repository-backed screens. Cloud case records omit
 * {@code cases.patient_name}, which remains on this device only (Data Privacy Act).
 */
public class DbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "medvault.db";
    private static final int DB_VERSION = 3;   // 2: notifications.is_pushed · 3: hashed passwords

    public static final String T_USERS = "users";
    public static final String T_CASES = "cases";
    public static final String T_EDITS = "case_edits";
    public static final String T_NOTIFS = "notifications";
    public static final String T_REFERENCE = "reference_items";
    public static final String T_REQUIREMENTS = "requirements";

    private static DbHelper instance;

    /** One shared helper for the whole app. */
    public static synchronized DbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_USERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "email TEXT NOT NULL UNIQUE,"
                + "password TEXT NOT NULL,"
                + "role TEXT NOT NULL,"
                + "first_name TEXT NOT NULL,"
                + "last_name TEXT NOT NULL,"
                + "active INTEGER NOT NULL DEFAULT 1,"
                + "specialty TEXT DEFAULT '',"
                + "medical_school TEXT DEFAULT '',"
                + "residency_training TEXT DEFAULT '',"
                + "photo_uri TEXT DEFAULT '',"
                + "certifications TEXT DEFAULT '',"
                + "year_level INTEGER DEFAULT 0,"
                + "attending_id INTEGER DEFAULT 0,"
                + "rotation TEXT DEFAULT '',"
                + "sub_specialty TEXT DEFAULT '',"
                + "years_experience INTEGER DEFAULT 0,"
                + "hospital_affiliations TEXT DEFAULT '',"
                + "fellowship_training TEXT DEFAULT '')");

        db.execSQL("CREATE TABLE " + T_CASES + " ("
                + "case_number TEXT PRIMARY KEY,"
                + "resident_id INTEGER NOT NULL,"
                + "patient_name TEXT DEFAULT '',"
                + "date_admitted TEXT DEFAULT '',"
                + "date_discharged TEXT DEFAULT '',"
                + "patient_age INTEGER DEFAULT 0,"
                + "gravidity INTEGER DEFAULT 0,"
                + "parity INTEGER DEFAULT 0,"
                + "tpal TEXT DEFAULT '',"
                + "category TEXT DEFAULT 'OB',"
                + "diagnosis TEXT DEFAULT '',"
                + "indication TEXT DEFAULT '',"
                + "procedure_name TEXT DEFAULT '',"
                + "procedure_date TEXT DEFAULT '',"
                + "anesthesia TEXT DEFAULT '',"
                + "outcome TEXT DEFAULT '',"
                + "resident_role TEXT DEFAULT '',"
                + "rotation TEXT DEFAULT '',"
                + "status TEXT NOT NULL DEFAULT 'PENDING',"
                + "complexity TEXT DEFAULT '',"
                + "remarks TEXT DEFAULT '',"
                + "reviewer_id INTEGER DEFAULT 0,"
                + "date_reviewed TEXT DEFAULT '',"
                + "created_at INTEGER DEFAULT 0,"
                + "updated_at INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_EDITS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "case_number TEXT NOT NULL,"
                + "field TEXT NOT NULL,"
                + "old_value TEXT,"
                + "new_value TEXT,"
                + "edited_at INTEGER NOT NULL,"
                + "editor_id INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_NOTIFS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "user_id INTEGER NOT NULL,"
                + "type TEXT NOT NULL,"
                + "title TEXT NOT NULL,"
                + "message TEXT NOT NULL,"
                + "case_number TEXT DEFAULT '',"
                + "dedup_key TEXT DEFAULT '',"
                + "created_at INTEGER NOT NULL,"
                + "is_read INTEGER NOT NULL DEFAULT 0,"
                + "is_pushed INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_REFERENCE + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "list_name TEXT NOT NULL,"
                + "value TEXT NOT NULL,"
                + "extra TEXT DEFAULT '',"
                + "position INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_REQUIREMENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "year_level INTEGER NOT NULL,"
                + "procedure_name TEXT NOT NULL,"
                + "minimum INTEGER NOT NULL)");

        db.execSQL("CREATE INDEX idx_cases_resident ON " + T_CASES + "(resident_id)");
        db.execSQL("CREATE INDEX idx_notifs_user ON " + T_NOTIFS + "(user_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 1. v1 → v2: keep everyone's data, add the "posted to phone" flag. Old rows count as
        //    already posted so the phone is not flooded with past notifications.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + T_NOTIFS + " ADD COLUMN is_pushed INTEGER NOT NULL DEFAULT 1");
        }
        // 2. v2 → v3: passwords were stored as typed; replace each with a salted hash.
        if (oldVersion < 3) {
            try (Cursor c = db.query(T_USERS, new String[]{"id", "password"}, null, null, null, null, null)) {
                while (c.moveToNext()) {
                    String pw = c.getString(1);
                    if (PasswordHasher.isHashed(pw)) continue;
                    ContentValues cv = new ContentValues();
                    cv.put("password", PasswordHasher.hash(pw));
                    db.update(T_USERS, cv, "id=?", new String[]{String.valueOf(c.getLong(0))});
                }
            }
        }
        if (newVersion <= 3) return;   // migrations above keep all data
        // 3. Anything else: sample data only, so rebuild from scratch.
        db.execSQL("DROP TABLE IF EXISTS " + T_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + T_CASES);
        db.execSQL("DROP TABLE IF EXISTS " + T_EDITS);
        db.execSQL("DROP TABLE IF EXISTS " + T_NOTIFS);
        db.execSQL("DROP TABLE IF EXISTS " + T_REFERENCE);
        db.execSQL("DROP TABLE IF EXISTS " + T_REQUIREMENTS);
        onCreate(db);
    }
}
