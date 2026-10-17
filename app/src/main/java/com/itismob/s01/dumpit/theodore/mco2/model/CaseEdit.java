package com.itismob.s01.dumpit.theodore.mco2.model;

/** One line of a case's edit history: which field changed, from what, to what, and when. */
public class CaseEdit {

    private long id;
    private String caseNumber;
    private String field;
    private String oldValue;
    private String newValue;
    private long editedAt;
    private long editorId;

    public CaseEdit() { }

    public CaseEdit(String caseNumber, String field, String oldValue, String newValue, long editedAt, long editorId) {
        this.caseNumber = caseNumber;
        this.field = field;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.editedAt = editedAt;
        this.editorId = editorId;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getCaseNumber() { return caseNumber; }
    public void setCaseNumber(String caseNumber) { this.caseNumber = caseNumber; }
    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getOldValue() { return oldValue; }
    public void setOldValue(String oldValue) { this.oldValue = oldValue; }
    public String getNewValue() { return newValue; }
    public void setNewValue(String newValue) { this.newValue = newValue; }
    public long getEditedAt() { return editedAt; }
    public void setEditedAt(long editedAt) { this.editedAt = editedAt; }
    public long getEditorId() { return editorId; }
    public void setEditorId(long editorId) { this.editorId = editorId; }
}
