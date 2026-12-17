package model;

import service.Validator;

// The parent class of all four user types in the system.
public abstract class User {
    private String userID;
    private String username;
    private String password;
    private String fullName;
    private String email;
    private String phone;
    private String status;      // ACTIVE or INACTIVE

    public User(String userID, String username, String password,
                String fullName, String email, String phone, String status) {
        this.userID = userID;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.status = status;
    }
    // there is no setUserID() on purpose: an ID must never change
    public String getUserID()   { return userID; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getFullName() { return fullName; }
    public String getEmail()    { return email; }
    public String getPhone()    { return phone; }
    public String getStatus()   { return status; }

    // A password must be at least 6 characters, with no spaces and no "|"
    public boolean setPassword(String newPassword) {
        if (Validator.isValidPassword(newPassword)) {
            this.password = newPassword;
            return true;
        }
        return false;
    }

    public boolean setFullName(String newName) {
        if (Validator.isNotEmpty(newName) && Validator.hasNoDelimiter(newName)) {
            this.fullName = newName.trim();
            return true;
        }
        return false;
    }

    public boolean setEmail(String newEmail) {
        if (Validator.isValidEmail(newEmail)) {
            this.email = newEmail.trim();
            return true;
        }
        return false;
    }

    public boolean setPhone(String newPhone) {
        if (Validator.isValidPhone(newPhone)) {
            this.phone = newPhone.trim();
            return true;
        }
        return false;
    }

    // Only the two agreed values are allowed.
    // Accounts with linked history can be made inactive.
    public boolean setStatus(String newStatus) {
        if (newStatus != null && (newStatus.equals("ACTIVE") || newStatus.equals("INACTIVE"))) {
            this.status = newStatus;
            return true;
        }
        return false;
    }

    public boolean isActive() {
        return status.equals("ACTIVE");
    }
    public abstract String getRole();
    public abstract String getDashboardTitle();
    public String toFileString() {
        return userID + "|" + username + "|" + password + "|" + fullName + "|"
                + email + "|" + phone + "|" + getRole() + "|" + status;
    }
}
