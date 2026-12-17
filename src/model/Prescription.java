package model;

import java.util.ArrayList;

// A prescription a doctor issues during a consultation.
public class Prescription {
    private String prescriptionID;
    private String consultationID;
    private String doctorID;
    private String patientID;
    private String issueDate;      // yyyy-MM-dd
    private String instructions;

    private ArrayList<Row> items = new ArrayList<>();

    public Prescription(String prescriptionID, String consultationID, String doctorID,
                        String patientID, String issueDate, String instructions) {
        this.prescriptionID = prescriptionID;
        this.consultationID = consultationID;
        this.doctorID = doctorID;
        this.patientID = patientID;
        this.issueDate = issueDate;
        this.instructions = instructions;
    }

    // there is no setPrescriptionID() on purpose: an ID must never change
    public String getPrescriptionID() { return prescriptionID; }
    public String getConsultationID() { return consultationID; }
    public String getDoctorID()       { return doctorID; }
    public String getPatientID()      { return patientID; }
    public String getIssueDate()      { return issueDate; }
    public String getInstructions()   { return instructions; }

    // Adds one medicine line to this prescription.
    public void addItem(Row item) {
        if (item != null) {
            items.add(item);
        }
    }

    public ArrayList<Row> getItems() {
        return items;
    }

    // A prescription with no medicine on it is not a prescription, so this is checked before one is saved.
    public boolean hasItems() {
        return items.size() > 0;
    }
}
