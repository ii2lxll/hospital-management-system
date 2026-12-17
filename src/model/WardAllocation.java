package model;

// One patient's allocation to a ward. Released allocations remain in the history.
public class WardAllocation {
    private String allocationID;
    private String wardID;
    private String patientID;
    private String admittedDate;
    private String releasedDate;

    public WardAllocation(String allocationID, String wardID, String patientID,
                          String admittedDate, String releasedDate) {
        this.allocationID = allocationID;
        this.wardID = wardID;
        this.patientID = patientID;
        this.admittedDate = admittedDate;
        this.releasedDate = releasedDate;
    }

    public String getAllocationID() { return allocationID; }
    public String getWardID() { return wardID; }
    public String getPatientID() { return patientID; }
    public String getAdmittedDate() { return admittedDate; }
    public String getReleasedDate() { return releasedDate; }
    public boolean isActive() { return releasedDate.isEmpty(); }
    public void release(String date) { releasedDate = date; }

    public String toFileString() {
        return allocationID + "|" + wardID + "|" + patientID + "|" + admittedDate + "|" + releasedDate;
    }
}
