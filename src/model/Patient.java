package model;

import java.time.LocalDate;
import java.time.Period;
import service.Validator;

// A patient.
public class Patient extends User {
    private String dateOfBirth;
    private String gender;
    private String bloodType;
    private String insuranceID;   // empty if the patient pays by themselves

    public Patient(String userID, String username, String password,
                   String fullName, String email, String phone,
                   String status, String dateOfBirth, String gender,
                   String bloodType, String insuranceID) {
        super(userID, username, password, fullName, email, phone, status);

        this.dateOfBirth = dateOfBirth == null ? "" : dateOfBirth.trim();
        this.gender = gender;
        this.bloodType = bloodType;
        this.insuranceID = insuranceID;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public String getGender() {
        return gender;
    }

    public String getBloodType() {
        return bloodType;
    }

    public boolean setBloodType(String newBloodType) {
        if (Validator.isNotEmpty(newBloodType) && Validator.hasNoDelimiter(newBloodType)) {
            this.bloodType = newBloodType.trim();
            return true;
        }
        return false;
    }

    public String getInsuranceID() {
        return insuranceID;
    }

    // an empty insurance ID is allowed because the patient may pay by themselves
    public boolean setInsuranceID(String newInsuranceID) {
        if (newInsuranceID == null) {
            return false;
        }
        if (!Validator.hasNoDelimiter(newInsuranceID)) {
            return false;
        }
        this.insuranceID = newInsuranceID.trim();
        return true;
    }

    // the age is worked out from the date of birth, it is never stored
    public int getAge() {
        if (!Validator.isValidDate(dateOfBirth)) {
            return 0;
        }
        LocalDate birthDate = LocalDate.parse(dateOfBirth);
        LocalDate today = LocalDate.now();
        return Period.between(birthDate, today).getYears();
    }

    @Override
    public String getRole() {
        return "Patient";
    }

    @Override
    public String getDashboardTitle() {
        return "Patient Dashboard";
    }

}
