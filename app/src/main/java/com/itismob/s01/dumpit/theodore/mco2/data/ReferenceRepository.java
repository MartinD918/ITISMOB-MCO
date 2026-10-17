package com.itismob.s01.dumpit.theodore.mco2.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.itismob.s01.dumpit.theodore.mco2.model.Requirement;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Standardized dropdown lists and board minimums (Reference List Sync).
 * Prototype: read from {@code assets/reference_lists.json} on first run and cached in SQLite.
 * Final app: the same JSON is downloaded over HTTPS, so the department can update lists
 * without releasing a new version.
 */
public class ReferenceRepository {

    public static final String LIST_PROCEDURES = "procedures";
    public static final String LIST_DIAGNOSES = "diagnoses";
    public static final String LIST_INDICATIONS = "indications";
    public static final String LIST_ANESTHESIA = "anesthesia";
    public static final String LIST_OUTCOMES = "outcomes";
    public static final String LIST_ROLES = "residentRoles";
    public static final String LIST_ROTATIONS = "rotations";
    public static final String LIST_MED_SCHOOLS = "medicalSchools";
    public static final String LIST_EVALUATION_DATES = "evaluationDates";

    /** Label for the free-text choice every dropdown offers. */
    public static final String OTHERS = "Others";

    private static final String ASSET = "reference_lists.json";

    private final Context context;
    private final DbHelper db;

    public ReferenceRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = DbHelper.getInstance(context);
        ensureLoaded();
    }

    public List<String> getProcedures() { return getList(LIST_PROCEDURES); }
    public List<String> getDiagnoses() { return getList(LIST_DIAGNOSES); }
    public List<String> getIndications() { return getList(LIST_INDICATIONS); }
    public List<String> getAnesthesiaTypes() { return getList(LIST_ANESTHESIA); }
    public List<String> getOutcomes() { return getList(LIST_OUTCOMES); }
    public List<String> getResidentRoles() { return getList(LIST_ROLES); }
    public List<String> getRotations() { return getList(LIST_ROTATIONS); }
    public List<String> getMedicalSchools() { return getList(LIST_MED_SCHOOLS); }
    /** ISO dates, oldest first. */
    public List<String> getEvaluationDates() { return getList(LIST_EVALUATION_DATES); }

    /** A list plus a trailing "Others" item, ready for a dropdown. */
    public List<String> withOthers(List<String> list) {
        List<String> copy = new ArrayList<>(list);
        copy.add(OTHERS);
        return copy;
    }

    /** "OB" or "GYN" for a standard procedure; "" if it is not in the list (an "Others" entry). */
    public String getProcedureCategory(String procedure) {
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_REFERENCE, new String[]{"extra"},
                "list_name=? AND value=?", new String[]{LIST_PROCEDURES, procedure}, null, null, null)) {
            return c.moveToFirst() ? c.getString(0) : "";
        }
    }

    /** Board minimums for one year level. */
    public List<Requirement> getRequirements(int yearLevel) {
        List<Requirement> out = new ArrayList<>();
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_REQUIREMENTS,
                new String[]{"year_level", "procedure_name", "minimum"},
                "year_level=?", new String[]{String.valueOf(yearLevel)}, null, null, "id")) {
            while (c.moveToNext()) {
                out.add(new Requirement(c.getInt(0), c.getString(1), c.getInt(2)));
            }
        }
        return out;
    }

    private List<String> getList(String listName) {
        List<String> out = new ArrayList<>();
        try (Cursor c = db.getReadableDatabase().query(DbHelper.T_REFERENCE, new String[]{"value"},
                "list_name=?", new String[]{listName}, null, null, "position")) {
            while (c.moveToNext()) out.add(c.getString(0));
        }
        return out;
    }

    // ---- loading (the "sync") -------------------------------------------------------------

    private void ensureLoaded() {
        SQLiteDatabase rdb = db.getReadableDatabase();
        try (Cursor c = rdb.rawQuery("SELECT COUNT(*) FROM " + DbHelper.T_REFERENCE, null)) {
            if (c.moveToFirst() && c.getInt(0) > 0) return;
        }
        try {
            load(readAsset());
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("Could not load " + ASSET, e);
        }
    }

    private String readAsset() throws IOException {
        try (InputStream in = context.getAssets().open(ASSET)) {
            byte[] bytes = new byte[in.available()];
            int read = 0;
            while (read < bytes.length) {
                int n = in.read(bytes, read, bytes.length - read);
                if (n < 0) break;
                read += n;
            }
            return new String(bytes, 0, read, StandardCharsets.UTF_8);
        }
    }

    private void load(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();
        try {
            JSONArray procedures = root.getJSONArray(LIST_PROCEDURES);
            for (int i = 0; i < procedures.length(); i++) {
                JSONObject p = procedures.getJSONObject(i);
                insertItem(w, LIST_PROCEDURES, p.getString("name"), p.getString("category"), i);
            }
            String[] plainLists = {LIST_DIAGNOSES, LIST_INDICATIONS, LIST_ANESTHESIA, LIST_OUTCOMES,
                    LIST_ROLES, LIST_ROTATIONS, LIST_MED_SCHOOLS, LIST_EVALUATION_DATES};
            for (String name : plainLists) {
                JSONArray arr = root.getJSONArray(name);
                for (int i = 0; i < arr.length(); i++) insertItem(w, name, arr.getString(i), "", i);
            }
            JSONArray reqs = root.getJSONArray("requirements");
            for (int i = 0; i < reqs.length(); i++) {
                JSONObject r = reqs.getJSONObject(i);
                ContentValues cv = new ContentValues();
                cv.put("year_level", r.getInt("yearLevel"));
                cv.put("procedure_name", r.getString("procedure"));
                cv.put("minimum", r.getInt("minimum"));
                w.insert(DbHelper.T_REQUIREMENTS, null, cv);
            }
            w.setTransactionSuccessful();
        } finally {
            w.endTransaction();
        }
    }

    private void insertItem(SQLiteDatabase w, String list, String value, String extra, int position) {
        ContentValues cv = new ContentValues();
        cv.put("list_name", list);
        cv.put("value", value);
        cv.put("extra", extra);
        cv.put("position", position);
        w.insert(DbHelper.T_REFERENCE, null, cv);
    }
}
