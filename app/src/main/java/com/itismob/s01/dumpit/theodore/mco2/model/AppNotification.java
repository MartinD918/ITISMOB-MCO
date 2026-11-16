package com.itismob.s01.dumpit.theodore.mco2.model;

/**
 * One item on the in-app Notifications page (Facebook-style list). {@code pushed} records that
 * it was also posted to the phone's notification shade (see ui/notifications/PhoneNotifier).
 * {@code dedupKey} stops the same reminder from being added twice
 * (e.g. "INCOMPLETE:OB-2026-0012" or "EVALUATION:2026-11-15").
 */
public class AppNotification {

    public static final String TYPE_APPROVED = "APPROVED";
    public static final String TYPE_FLAGGED = "FLAGGED";
    public static final String TYPE_INCOMPLETE = "INCOMPLETE";
    public static final String TYPE_EVALUATION = "EVALUATION";
    public static final String TYPE_NEW_CASE = "NEW_CASE";   // to attendings: a case awaits review

    private long id;
    private long userId;
    private String type;
    private String title;
    private String message;
    private String caseNumber = "";
    private String dedupKey = "";
    private long createdAt;
    private boolean read;
    private boolean pushed;

    public AppNotification() { }

    public AppNotification(long userId, String type, String title, String message,
                           String caseNumber, String dedupKey, long createdAt) {
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.message = message;
        this.caseNumber = caseNumber == null ? "" : caseNumber;
        this.dedupKey = dedupKey == null ? "" : dedupKey;
        this.createdAt = createdAt;
    }

    public boolean hasCase() { return caseNumber != null && !caseNumber.isEmpty(); }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getCaseNumber() { return caseNumber; }
    public void setCaseNumber(String caseNumber) { this.caseNumber = caseNumber; }
    public String getDedupKey() { return dedupKey; }
    public void setDedupKey(String dedupKey) { this.dedupKey = dedupKey; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public boolean isPushed() { return pushed; }
    public void setPushed(boolean pushed) { this.pushed = pushed; }
}
