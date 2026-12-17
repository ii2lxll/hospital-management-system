package model;

// One reading of one assessment type taken during a consultation, together with the grade that was worked out for it.
public class MedicalAssessment {
    public static final String NORMAL = "NORMAL";
    public static final String BORDERLINE = "BORDERLINE";
    public static final String CRITICAL = "CRITICAL";
    public static final String UNKNOWN = "UNKNOWN";

    private String assessmentID;
    private String consultationID;
    private String assessmentTypeID;
    private double readingValue;
    private String grade;

    public MedicalAssessment(String assessmentID, String consultationID,
                             String assessmentTypeID, double readingValue, String grade) {
        this.assessmentID = assessmentID;
        this.consultationID = consultationID;
        this.assessmentTypeID = assessmentTypeID;
        this.readingValue = readingValue;
        this.grade = grade;
    }

    public String getAssessmentID()     { return assessmentID; }
    public String getConsultationID()   { return consultationID; }
    public String getAssessmentTypeID() { return assessmentTypeID; }
    public double getReadingValue()     { return readingValue; }
    public String getGrade()            { return grade; }

    // Grades the reading against the limits on the assessment type.
    public String calculateGrade(Row type) {
        if (type == null) {
            this.grade = UNKNOWN;
            return this.grade;
        }

        if (readingValue <= type.number("normalMax")) {
            this.grade = NORMAL;
        } else if (readingValue <= type.number("borderlineMax")) {
            this.grade = BORDERLINE;
        } else {
            this.grade = CRITICAL;
        }

        return this.grade;
    }
}
