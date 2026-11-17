package com.itismob.s01.dumpit.theodore.mco2.model;

import java.util.ArrayList;
import java.util.List;

/**
 * One MedVault account. A single class covers all three roles; fields that only
 * apply to one role (year level for residents, sub-specialty for attendings) are
 * simply left empty for the others.
 */
public class User {

    public static final String ROLE_RESIDENT = "RESIDENT";
    public static final String ROLE_ATTENDING = "ATTENDING";
    public static final String ROLE_ADMIN = "ADMIN";

    private long id;
    private String email;
    private String password;          // salted PBKDF2 hash once saved (see util/PasswordHasher)
    private String role;
    private String firstName;
    private String lastName;
    private boolean active = true;

    // Shared profile fields
    private String specialty = "";
    private String medicalSchool = "";
    private String residencyTraining = "";
    private String photoUri = "";
    private List<String> certifications = new ArrayList<>();

    // Resident-only
    private int yearLevel;            // 1–4, 0 for non-residents
    private long attendingId;         // supervising attending, 0 if unassigned
    private String rotation = "";     // current rotation, e.g. "Obstetrics"

    // Attending-only
    private String subSpecialty = "";
    private int yearsExperience;
    private String hospitalAffiliations = "";
    private String fellowshipTraining = "";

    public User() { }

    public User(long id, String email, String password, String role, String firstName, String lastName) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.role = role;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    /** "Dr. Elara De Guzman" */
    public String getDisplayName() {
        return "Dr. " + firstName + " " + lastName;
    }

    /** "De Guzman, Elara" — used in sorted lists. */
    public String getSortName() {
        return lastName + ", " + firstName;
    }

    public boolean isResident() { return ROLE_RESIDENT.equals(role); }
    public boolean isAttending() { return ROLE_ATTENDING.equals(role); }
    public boolean isAdmin() { return ROLE_ADMIN.equals(role); }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }
    public String getMedicalSchool() { return medicalSchool; }
    public void setMedicalSchool(String medicalSchool) { this.medicalSchool = medicalSchool; }
    public String getResidencyTraining() { return residencyTraining; }
    public void setResidencyTraining(String residencyTraining) { this.residencyTraining = residencyTraining; }
    public String getPhotoUri() { return photoUri; }
    public void setPhotoUri(String photoUri) { this.photoUri = photoUri; }
    public List<String> getCertifications() { return certifications; }
    public void setCertifications(List<String> certifications) { this.certifications = certifications; }
    public int getYearLevel() { return yearLevel; }
    public void setYearLevel(int yearLevel) { this.yearLevel = yearLevel; }
    public long getAttendingId() { return attendingId; }
    public void setAttendingId(long attendingId) { this.attendingId = attendingId; }
    public String getRotation() { return rotation; }
    public void setRotation(String rotation) { this.rotation = rotation; }
    public String getSubSpecialty() { return subSpecialty; }
    public void setSubSpecialty(String subSpecialty) { this.subSpecialty = subSpecialty; }
    public int getYearsExperience() { return yearsExperience; }
    public void setYearsExperience(int yearsExperience) { this.yearsExperience = yearsExperience; }
    public String getHospitalAffiliations() { return hospitalAffiliations; }
    public void setHospitalAffiliations(String hospitalAffiliations) { this.hospitalAffiliations = hospitalAffiliations; }
    public String getFellowshipTraining() { return fellowshipTraining; }
    public void setFellowshipTraining(String fellowshipTraining) { this.fellowshipTraining = fellowshipTraining; }
}
