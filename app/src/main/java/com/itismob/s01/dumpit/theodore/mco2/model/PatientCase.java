package com.itismob.s01.dumpit.theodore.mco2.model;

/**
 * One logged patient case. The case number is the key: the first resident to log a
 * number owns it (Case Ownership Lock). The patient name is kept for the owning
 * resident only and must never be shown in attending or admin views.
 * Dates are ISO strings ("2026-10-17") so they sort and compare as text.
 */
public class PatientCase {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_FLAGGED = "FLAGGED";

    public static final String COMPLEXITY_ROUTINE = "ROUTINE";
    public static final String COMPLEXITY_COMPLEX = "COMPLEX";

    public static final String CATEGORY_OB = "OB";
    public static final String CATEGORY_GYN = "GYN";

    private String caseNumber;
    private long residentId;
    private String patientName = "";
    private String dateAdmitted = "";
    private String dateDischarged = "";
    private int patientAge;
    private int gravidity;
    private int parity;
    private String tpal = "";            // "T-P-A-L", e.g. "1-0-0-1"
    private String category = CATEGORY_OB;
    private String diagnosis = "";
    private String indication = "";
    private String procedure = "";
    private String procedureDate = "";
    private String anesthesia = "";
    private String outcome = "";         // histopathology or outcome
    private String residentRole = "";    // Primary Surgeon, First Assist, ...
    private String rotation = "";
    private String status = STATUS_PENDING;
    private String complexity = "";      // empty until an attending tags it
    private String remarks = "";
    private long reviewerId;             // attending who reviewed, 0 if not yet
    private String dateReviewed = "";
    private long createdAt;
    private long updatedAt;

    public PatientCase() { }

    public boolean isPending() { return STATUS_PENDING.equals(status); }
    public boolean isApproved() { return STATUS_APPROVED.equals(status); }
    public boolean isFlagged() { return STATUS_FLAGGED.equals(status); }

    /** Residents may only edit cases that are still pending or flagged for revision. */
    public boolean isEditable() { return isPending() || isFlagged(); }

    public String getCaseNumber() { return caseNumber; }
    public void setCaseNumber(String caseNumber) { this.caseNumber = caseNumber; }
    public long getResidentId() { return residentId; }
    public void setResidentId(long residentId) { this.residentId = residentId; }
    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }
    public String getDateAdmitted() { return dateAdmitted; }
    public void setDateAdmitted(String dateAdmitted) { this.dateAdmitted = dateAdmitted; }
    public String getDateDischarged() { return dateDischarged; }
    public void setDateDischarged(String dateDischarged) { this.dateDischarged = dateDischarged; }
    public int getPatientAge() { return patientAge; }
    public void setPatientAge(int patientAge) { this.patientAge = patientAge; }
    public int getGravidity() { return gravidity; }
    public void setGravidity(int gravidity) { this.gravidity = gravidity; }
    public int getParity() { return parity; }
    public void setParity(int parity) { this.parity = parity; }
    public String getTpal() { return tpal; }
    public void setTpal(String tpal) { this.tpal = tpal; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getIndication() { return indication; }
    public void setIndication(String indication) { this.indication = indication; }
    public String getProcedure() { return procedure; }
    public void setProcedure(String procedure) { this.procedure = procedure; }
    public String getProcedureDate() { return procedureDate; }
    public void setProcedureDate(String procedureDate) { this.procedureDate = procedureDate; }
    public String getAnesthesia() { return anesthesia; }
    public void setAnesthesia(String anesthesia) { this.anesthesia = anesthesia; }
    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }
    public String getResidentRole() { return residentRole; }
    public void setResidentRole(String residentRole) { this.residentRole = residentRole; }
    public String getRotation() { return rotation; }
    public void setRotation(String rotation) { this.rotation = rotation; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getComplexity() { return complexity; }
    public void setComplexity(String complexity) { this.complexity = complexity; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public long getReviewerId() { return reviewerId; }
    public void setReviewerId(long reviewerId) { this.reviewerId = reviewerId; }
    public String getDateReviewed() { return dateReviewed; }
    public void setDateReviewed(String dateReviewed) { this.dateReviewed = dateReviewed; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
