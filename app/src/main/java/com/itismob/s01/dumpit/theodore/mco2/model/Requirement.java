package com.itismob.s01.dumpit.theodore.mco2.model;

/** Board minimum: a resident in {@code yearLevel} must log at least {@code minimum} of {@code procedure}. */
public class Requirement {

    private int yearLevel;
    private String procedure;
    private int minimum;

    public Requirement() { }

    public Requirement(int yearLevel, String procedure, int minimum) {
        this.yearLevel = yearLevel;
        this.procedure = procedure;
        this.minimum = minimum;
    }

    public int getYearLevel() { return yearLevel; }
    public void setYearLevel(int yearLevel) { this.yearLevel = yearLevel; }
    public String getProcedure() { return procedure; }
    public void setProcedure(String procedure) { this.procedure = procedure; }
    public int getMinimum() { return minimum; }
    public void setMinimum(int minimum) { this.minimum = minimum; }
}
