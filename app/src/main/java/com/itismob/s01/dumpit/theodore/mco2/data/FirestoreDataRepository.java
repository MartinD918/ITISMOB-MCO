package com.itismob.s01.dumpit.theodore.mco2.data;

import android.content.Context;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;
import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;
import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Firestore adapter for authenticated profiles and case records; reference data stays local. */
public class FirestoreDataRepository {

    private static final String TAG = "FirestoreDataRepo";
    private final Context context;
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public interface ProfileCallback {
        void onResult(User user, String error);
    }

    public FirestoreDataRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Loads a role profile by the Firebase Auth UID. The role is never accepted from local data alone. */
    public void loadProfile(String uid, String email, ProfileCallback callback) {
        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(snapshot -> {
                    User local = new UserRepository(context).findByEmail(email);
                    if (local == null || !snapshot.exists()) {
                        callback.onResult(null, "Create the matching users/{uid} profile in Cloud Firestore first.");
                        return;
                    }
                    long id = number(snapshot, "local_id", 0L);
                    String role = snapshot.getString("role");
                    boolean active = Boolean.TRUE.equals(snapshot.getBoolean("active"));
                    if (id != local.getId() || role == null || !role.equals(local.getRole())) {
                        callback.onResult(null, "The Firestore profile does not match this app account.");
                        return;
                    }
                    local.setActive(active);
                    String first = snapshot.getString("first_name");
                    String last = snapshot.getString("last_name");
                    if (first != null) local.setFirstName(first);
                    if (last != null) local.setLastName(last);
                    local.setSpecialty(orLocal(snapshot.getString("specialty"), local.getSpecialty()));
                    local.setMedicalSchool(orLocal(snapshot.getString("medical_school"), local.getMedicalSchool()));
                    local.setResidencyTraining(orLocal(snapshot.getString("residency_training"), local.getResidencyTraining()));
                    local.setYearLevel((int) number(snapshot, "year_level", local.getYearLevel()));
                    local.setAttendingId(number(snapshot, "attending_id", local.getAttendingId()));
                    local.setRotation(orLocal(snapshot.getString("rotation"), local.getRotation()));
                    local.setSubSpecialty(orLocal(snapshot.getString("sub_specialty"), local.getSubSpecialty()));
                    local.setYearsExperience((int) number(snapshot, "years_experience", local.getYearsExperience()));
                    local.setHospitalAffiliations(orLocal(snapshot.getString("hospital_affiliations"), local.getHospitalAffiliations()));
                    local.setFellowshipTraining(orLocal(snapshot.getString("fellowship_training"), local.getFellowshipTraining()));
                    Object certifications = snapshot.get("certifications");
                    if (certifications instanceof java.util.List) {
                        java.util.List<String> values = new java.util.ArrayList<>();
                        for (Object value : (java.util.List<?>) certifications) {
                            if (value instanceof String) values.add((String) value);
                        }
                        local.setCertifications(values);
                    }
                    new UserRepository(context).cacheRemoteProfile(local);
                    callback.onResult(active ? local : null,
                            active ? null : "This account is inactive. Contact the administrator.");
                })
                .addOnFailureListener(error -> {
                    Log.e(TAG, "Could not load authenticated profile", error);
                    callback.onResult(null, "Could not load your Firestore profile. Check connection and rules.");
                });
    }

    /** Persists editable account/profile fields to the pre-provisioned Auth UID document. */
    public void saveUserProfile(User user) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        String currentUid = auth.getCurrentUser() == null ? null : auth.getCurrentUser().getUid();
        if (currentUid != null && new SessionManager(context).getUserId() == user.getId()) {
            firestore.collection("users").document(currentUid).set(toUserDocument(user), SetOptions.merge())
                    .addOnFailureListener(e -> Log.e(TAG, "Could not update own cloud profile", e));
            return;
        }
        // Administrators may update another already-provisioned user's profile by its local ID.
        firestore.collection("users").whereEqualTo("local_id", user.getId()).get()
                .addOnSuccessListener(results -> {
                    Map<String, Object> fields = toUserDocument(user);
                    for (DocumentSnapshot document : results.getDocuments()) {
                        document.getReference().set(fields, SetOptions.merge())
                                .addOnFailureListener(e -> Log.e(TAG, "Could not update cloud profile", e));
                    }
                    if (results.isEmpty()) Log.w(TAG, "No pre-provisioned cloud profile for local user " + user.getId());
                })
                .addOnFailureListener(e -> Log.e(TAG, "Could not find cloud profile to update", e));
    }

    private static Map<String, Object> toUserDocument(User user) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("local_id", user.getId());
        fields.put("email", user.getEmail());
        fields.put("role", user.getRole());
        fields.put("active", user.isActive());
        fields.put("first_name", user.getFirstName());
        fields.put("last_name", user.getLastName());
        fields.put("specialty", user.getSpecialty());
        fields.put("medical_school", user.getMedicalSchool());
        fields.put("residency_training", user.getResidencyTraining());
        fields.put("year_level", user.getYearLevel());
        fields.put("attending_id", user.getAttendingId());
        fields.put("rotation", user.getRotation());
        fields.put("sub_specialty", user.getSubSpecialty());
        fields.put("years_experience", user.getYearsExperience());
        fields.put("hospital_affiliations", user.getHospitalAffiliations());
        fields.put("fellowship_training", user.getFellowshipTraining());
        fields.put("certifications", new java.util.ArrayList<>(user.getCertifications()));
        return fields;
    }

    /** Provisions a new Firebase Auth account and Firestore profile without signing out the admin. */
    public void provisionUserAccount(User user, String rawPassword, ProfileCallback callback) {
        FirebaseApp provisionApp = getOrCreateProvisionApp();
        FirebaseAuth secondaryAuth = FirebaseAuth.getInstance(provisionApp);
        secondaryAuth.createUserWithEmailAndPassword(user.getEmail().trim(), rawPassword)
                .addOnSuccessListener(result -> {
                    if (result.getUser() == null) {
                        callback.onResult(null, "Firebase Auth did not return a user ID.");
                        return;
                    }
                    String uid = result.getUser().getUid();
                    firestore.collection("users").document(uid).set(toUserDocument(user))
                            .addOnSuccessListener(unused -> {
                                secondaryAuth.signOut();
                                callback.onResult(user, null);
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Could not create Firestore user profile", e);
                                secondaryAuth.signOut();
                                callback.onResult(null, "Auth created, but Firestore profile failed: " + e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Could not create Firebase Auth account", e);
                    callback.onResult(null, "Could not provision Firebase account: " + e.getMessage());
                });
    }

    private FirebaseApp getOrCreateProvisionApp() {
        final String name = "AdminProvisioner";
        for (FirebaseApp app : FirebaseApp.getApps(context)) {
            if (name.equals(app.getName())) return app;
        }
        return FirebaseApp.initializeApp(context, FirebaseApp.getInstance().getOptions(), name);
    }

    /** Listens to only the cases the signed-in role is allowed to see and refreshes SQLite cache rows. */
    public ListenerRegistration listenForCases(User user) {
        return listenForCases(user, null);
    }

    /** Listens to cases visible to the signed-in role, caches them locally, and notifies {@code onUpdated}. */
    public ListenerRegistration listenForCases(User user, Runnable onUpdated) {
        com.google.firebase.firestore.Query query = firestore.collection("cases");
        if (user.isResident()) query = query.whereEqualTo("resident_id", user.getId());
        else if (user.isAttending()) query = query.whereEqualTo("attending_id", user.getId());
        return query.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                Log.e(TAG, "Case listener failed", error);
                return;
            }
            if (snapshot == null) return;
            CaseRepository cases = new CaseRepository(context);
            boolean updated = false;
            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                PatientCase remote = fromCaseDocument(doc);
                if (remote != null) {
                    cases.cacheRemoteCase(remote);
                    updated = true;
                }
            }
            if (updated && onUpdated != null) onUpdated.run();
        });
    }

    /** Uploads case fields except the local-only patient name. */
    public void saveCase(PatientCase c, long attendingId, boolean createOnly) {
        saveCase(c, attendingId, createOnly, null);
    }

    /** Uploads case fields except the local-only patient name, reporting errors to {@code onError}. */
    public void saveCase(PatientCase c, long attendingId, boolean createOnly, Consumer<String> onError) {
        Map<String, Object> fields = toCaseDocument(c, attendingId);
        com.google.firebase.firestore.DocumentReference ref = firestore.collection("cases").document(c.getCaseNumber());
        com.google.android.gms.tasks.Task<Void> task = createOnly
                // Firestore rules accept this only as a new document; existing case numbers cannot be claimed.
                ? ref.set(fields)
                : ref.set(fields, SetOptions.merge());
        task.addOnFailureListener(e -> {
            Log.e(TAG, createOnly ? "Could not create cloud case" : "Could not update cloud case", e);
            if (onError != null) onError.accept(e.getMessage());
        });
    }

    private static Map<String, Object> toCaseDocument(PatientCase c, long attendingId) {
        Map<String, Object> data = new HashMap<>();
        data.put("case_number", c.getCaseNumber());
        data.put("resident_id", c.getResidentId());
        data.put("attending_id", attendingId);
        data.put("date_admitted", c.getDateAdmitted());
        data.put("date_discharged", c.getDateDischarged());
        data.put("patient_age", c.getPatientAge());
        data.put("gravidity", c.getGravidity());
        data.put("parity", c.getParity());
        data.put("tpal", c.getTpal());
        data.put("category", c.getCategory());
        data.put("diagnosis", c.getDiagnosis());
        data.put("indication", c.getIndication());
        data.put("procedure_name", c.getProcedure());
        data.put("procedure_date", c.getProcedureDate());
        data.put("anesthesia", c.getAnesthesia());
        data.put("outcome", c.getOutcome());
        data.put("resident_role", c.getResidentRole());
        data.put("rotation", c.getRotation());
        data.put("status", c.getStatus());
        data.put("complexity", c.getComplexity());
        data.put("remarks", c.getRemarks());
        data.put("reviewer_id", c.getReviewerId());
        data.put("date_reviewed", c.getDateReviewed());
        data.put("created_at", c.getCreatedAt());
        data.put("updated_at", c.getUpdatedAt());
        return data;
    }

    private static PatientCase fromCaseDocument(DocumentSnapshot d) {
        PatientCase c = new PatientCase();
        c.setCaseNumber(d.getId());
        c.setResidentId(number(d, "resident_id", 0L));
        c.setDateAdmitted(string(d, "date_admitted"));
        c.setDateDischarged(string(d, "date_discharged"));
        c.setPatientAge((int) number(d, "patient_age", 0L));
        c.setGravidity((int) number(d, "gravidity", 0L));
        c.setParity((int) number(d, "parity", 0L));
        c.setTpal(string(d, "tpal"));
        c.setCategory(string(d, "category"));
        c.setDiagnosis(string(d, "diagnosis"));
        c.setIndication(string(d, "indication"));
        c.setProcedure(string(d, "procedure_name"));
        c.setProcedureDate(string(d, "procedure_date"));
        c.setAnesthesia(string(d, "anesthesia"));
        c.setOutcome(string(d, "outcome"));
        c.setResidentRole(string(d, "resident_role"));
        c.setRotation(string(d, "rotation"));
        c.setStatus(string(d, "status"));
        c.setComplexity(string(d, "complexity"));
        c.setRemarks(string(d, "remarks"));
        c.setReviewerId(number(d, "reviewer_id", 0L));
        c.setDateReviewed(string(d, "date_reviewed"));
        c.setCreatedAt(number(d, "created_at", 0L));
        c.setUpdatedAt(number(d, "updated_at", 0L));
        return c.getResidentId() == 0 ? null : c;
    }

    private static String string(DocumentSnapshot d, String key) {
        String value = d.getString(key);
        return value == null ? "" : value;
    }

    private static String orLocal(String remote, String local) {
        return remote == null ? local : remote;
    }

    private static long number(DocumentSnapshot d, String key, long fallback) {
        Object value = d.get(key);
        return value instanceof Number ? ((Number) value).longValue() : fallback;
    }
}
