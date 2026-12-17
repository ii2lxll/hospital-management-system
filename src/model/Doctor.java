package model;

import service.Validator;

// A doctor.
public class Doctor extends User {
    private String specialtyID;
    private String managerID;

    public Doctor(String userID, String username, String password,
                  String fullName, String email, String phone,
                  String status, String specialtyID, String managerID) {
        super(userID, username, password, fullName, email, phone, status);

        this.specialtyID = specialtyID;
        this.managerID = managerID;
    }

    public String getSpecialtyID() {
        return specialtyID;
    }

    public boolean setSpecialtyID(String newSpecialtyID) {
        if (Validator.isNotEmpty(newSpecialtyID) && Validator.hasNoDelimiter(newSpecialtyID)) {
            this.specialtyID = newSpecialtyID.trim();
            return true;
        }
        return false;
    }

    public String getManagerID() {
        return managerID;
    }

    // the admin assigns the doctor to a medical manager
    public void assignManager(String newManagerID) {
        if (Validator.isNotEmpty(newManagerID) && Validator.hasNoDelimiter(newManagerID)) {
            this.managerID = newManagerID.trim();
        }
    }

    @Override
    public String getRole() {
        return "Doctor";
    }

    @Override
    public String getDashboardTitle() {
        return "Doctor Dashboard";
    }

}
