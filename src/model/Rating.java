package model;

import service.Validator;

// A score and comment a patient submits about a doctor or about a clinic visit.
public class Rating {
    public static final String DOCTOR = "DOCTOR";
    public static final String CLINIC = "CLINIC";

    public static final int MIN_SCORE = 1;
    public static final int MAX_SCORE = 5;

    private String ratingID;
    private String patientID;
    private String targetType;   // DOCTOR or CLINIC
    private String targetID;
    private int score;           // 1 to 5
    private String comment;
    private String ratingDate;   // yyyy-MM-dd

    public Rating(String ratingID, String patientID, String targetType, String targetID,
                  int score, String comment, String ratingDate) {
        this.ratingID = ratingID;
        this.patientID = patientID;
        this.targetType = targetType;
        this.targetID = targetID;
        this.score = score;
        this.comment = comment;
        this.ratingDate = ratingDate;
    }

    // there is no setRatingID() on purpose: an ID must never change
    public String getRatingID()   { return ratingID; }
    public String getPatientID()  { return patientID; }
    public String getTargetType() { return targetType; }
    public String getTargetID()   { return targetID; }
    public int getScore()         { return score; }
    public String getComment()    { return comment; }
    public String getRatingDate() { return ratingDate; }

    // A score can only be 1 to 5.
    public boolean setScore(int newScore) {
        if (Validator.isInRange(newScore, MIN_SCORE, MAX_SCORE)) {
            this.score = newScore;
            return true;
        }
        return false;
    }

    public boolean isForDoctor() {
        return targetType.equals(DOCTOR);
    }

    public boolean isForClinic() {
        return targetType.equals(CLINIC);
    }
}
