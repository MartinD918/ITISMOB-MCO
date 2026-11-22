package com.itismob.s01.dumpit.theodore.mco2.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.util.PasswordHasher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Accounts: login check, lists by role, and admin add / edit / deactivate. */
public class UserRepository {

    private final DbHelper db;
    private final Context context;

    public UserRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = DbHelper.getInstance(this.context);
        SampleData.ensureSeeded(this.context);
    }

    /** The matching active account, or null if the email/password is wrong or the account is deactivated. */
    public User authenticate(String email, String password) {
        User u = findByEmail(email);
        if (u == null || !u.isActive() || !PasswordHasher.verify(password, u.getPassword())) return null;
        return u;
    }

    public User findByEmail(String email) {
        List<User> list = query("LOWER(email)=LOWER(?)", new String[]{email.trim()});
        return list.isEmpty() ? null : list.get(0);
    }

    public User getUser(long id) {
        List<User> list = query("id=?", new String[]{String.valueOf(id)});
        return list.isEmpty() ? null : list.get(0);
    }

    public List<User> getAllUsers() { return query(null, null); }

    /** Active residents, sorted by surname. */
    public List<User> getResidents() {
        return query("role=? AND active=1", new String[]{User.ROLE_RESIDENT});
    }

    /** Active attendings, sorted by surname. */
    public List<User> getAttendings() {
        return query("role=? AND active=1", new String[]{User.ROLE_ATTENDING});
    }

    /** Active residents supervised by one attending. */
    public List<User> getResidentsOf(long attendingId) {
        return query("role=? AND active=1 AND attending_id=?",
                new String[]{User.ROLE_RESIDENT, String.valueOf(attendingId)});
    }

    public boolean emailExists(String email) { return findByEmail(email) != null; }

    /** Adds an account and returns its new id, or -1 if the email is already used. */
    public long insertUser(User user) {
        if (emailExists(user.getEmail())) return -1;
        long id = db.getWritableDatabase().insert(DbHelper.T_USERS, null, toValues(user));
        user.setId(id);
        return id;
    }

    public void updateUser(User user) {
        db.getWritableDatabase().update(DbHelper.T_USERS, toValues(user), "id=?",
                new String[]{String.valueOf(user.getId())});
        new FirestoreDataRepository(context).saveUserProfile(user);
    }

    /** Stores a verified Firestore profile in the existing SQLite UI cache without echoing it back. */
    void cacheRemoteProfile(User user) {
        db.getWritableDatabase().update(DbHelper.T_USERS, toValues(user), "id=?",
                new String[]{String.valueOf(user.getId())});
    }

    public void setActive(long userId, boolean active) {
        ContentValues cv = new ContentValues();
        cv.put("active", active ? 1 : 0);
        db.getWritableDatabase().update(DbHelper.T_USERS, cv, "id=?", new String[]{String.valueOf(userId)});
        User user = getUser(userId);
        if (user != null) new FirestoreDataRepository(context).saveUserProfile(user);
    }

    // ---- mapping ------------------------------------------------------------------------

    private List<User> query(String where, String[] args) {
        List<User> out = new ArrayList<>();
        SQLiteDatabase r = db.getReadableDatabase();
        try (Cursor c = r.query(DbHelper.T_USERS, null, where, args, null, null,
                "last_name COLLATE NOCASE, first_name COLLATE NOCASE")) {
            while (c.moveToNext()) out.add(fromCursor(c));
        }
        return out;
    }

    private static User fromCursor(Cursor c) {
        User u = new User();
        u.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        u.setEmail(str(c, "email"));
        u.setPassword(str(c, "password"));
        u.setRole(str(c, "role"));
        u.setFirstName(str(c, "first_name"));
        u.setLastName(str(c, "last_name"));
        u.setActive(c.getInt(c.getColumnIndexOrThrow("active")) == 1);
        u.setSpecialty(str(c, "specialty"));
        u.setMedicalSchool(str(c, "medical_school"));
        u.setResidencyTraining(str(c, "residency_training"));
        u.setPhotoUri(str(c, "photo_uri"));
        String certs = str(c, "certifications");
        u.setCertifications(certs.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(certs.split("\n"))));
        u.setYearLevel(c.getInt(c.getColumnIndexOrThrow("year_level")));
        u.setAttendingId(c.getLong(c.getColumnIndexOrThrow("attending_id")));
        u.setRotation(str(c, "rotation"));
        u.setSubSpecialty(str(c, "sub_specialty"));
        u.setYearsExperience(c.getInt(c.getColumnIndexOrThrow("years_experience")));
        u.setHospitalAffiliations(str(c, "hospital_affiliations"));
        u.setFellowshipTraining(str(c, "fellowship_training"));
        return u;
    }

    private static ContentValues toValues(User u) {
        ContentValues cv = new ContentValues();
        cv.put("email", u.getEmail().trim());
        // Plain passwords (new account, changed password) are hashed here; stored hashes pass through.
        String pw = u.getPassword();
        cv.put("password", PasswordHasher.isHashed(pw) ? pw : PasswordHasher.hash(pw));
        cv.put("role", u.getRole());
        cv.put("first_name", u.getFirstName());
        cv.put("last_name", u.getLastName());
        cv.put("active", u.isActive() ? 1 : 0);
        cv.put("specialty", u.getSpecialty());
        cv.put("medical_school", u.getMedicalSchool());
        cv.put("residency_training", u.getResidencyTraining());
        cv.put("photo_uri", u.getPhotoUri());
        cv.put("certifications", String.join("\n", u.getCertifications()));
        cv.put("year_level", u.getYearLevel());
        cv.put("attending_id", u.getAttendingId());
        cv.put("rotation", u.getRotation());
        cv.put("sub_specialty", u.getSubSpecialty());
        cv.put("years_experience", u.getYearsExperience());
        cv.put("hospital_affiliations", u.getHospitalAffiliations());
        cv.put("fellowship_training", u.getFellowshipTraining());
        return cv;
    }

    static String str(Cursor c, String col) {
        String s = c.getString(c.getColumnIndexOrThrow(col));
        return s == null ? "" : s;
    }
}
