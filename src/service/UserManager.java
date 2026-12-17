package service;

import java.util.ArrayList;
import model.AdminStaff;
import model.Doctor;
import model.MedicalManager;
import model.Patient;
import model.User;

public class UserManager {
    // UserManager
    // Returns every user in the system.
    public ArrayList<User> getAllUsers() {
        ArrayList<User> users = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("users.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 8) {
                continue;
            }
            User user = buildUser(fields);
            if (user != null) {
                users.add(user);
            }
        }

        return users;
    }

    // Finds one user by ID.
    public User getUserByID(String userID) {
        ArrayList<String> lines = FileManager.readAll("users.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 8) {
                continue;
            }
            if (fields[0].equals(userID)) {
                return buildUser(fields);
            }
        }

        return null;
    }

    // Checks whether a username is already used by someone.
    public boolean isUsernameTaken(String username) {
        ArrayList<String> lines = FileManager.readAll("users.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 8) {
                continue;
            }
            if (fields[1].equals(username)) {
                return true;
            }
        }

        return false;
    }

    // Creates the next user ID for a role, for example DR003.
    public String generateUserID(String role) {
        if (role.equals("Admin Staff")) {
            return FileManager.nextID("AD", "users.txt");
        } else if (role.equals("Medical Manager")) {
            return FileManager.nextID("MM", "users.txt");
        } else if (role.equals("Doctor")) {
            return FileManager.nextID("DR", "users.txt");
        } else if (role.equals("Patient")) {
            return FileManager.nextID("PT", "users.txt");
        }

        return "";
    }

    // Adds a new user to users.txt and to the file for that role.
    public boolean addUser(User user) {
        if (!validUser(user) || getUserByID(user.getUserID()) != null || isUsernameTaken(user.getUsername())) {
            return false;
        }

        ArrayList<String> users = FileManager.readAll("users.txt");
        String file = detailFileFor(user.getRole());
        ArrayList<String> details = FileManager.readAll(file);
        users.add(user.toFileString());
        details.add(detailLineFor(user));
        return FileManager.writePair("users.txt", users, file, details);
    }

    public boolean updateUser(User user) {
        User old = getUserByID(user.getUserID());
        if (old == null || !old.getRole().equals(user.getRole()) || !validUser(user)) return false;
        String file = detailFileFor(user.getRole());
        ArrayList<String> users = FileManager.readAll("users.txt");
        ArrayList<String> details = FileManager.readAll(file);
        for (int i = 0; i < users.size(); i++) {
            if (FileManager.splitLine(users.get(i))[0].equals(user.getUserID())) {
                users.set(i, user.toFileString());
            }
        }
        details.removeIf(line -> FileManager.splitLine(line)[0].equals(user.getUserID()));
        details.add(detailLineFor(user));
        return FileManager.writePair("users.txt", users, file, details);
    }

    // Delete unused accounts. Preserve referenced accounts as inactive history.
    public boolean deleteUser(String userID) {
        User user = getUserByID(userID);
        if (user == null) return false;
        if (user instanceof AdminStaff && user.isActive()) {
            int admins = 0;
            for (User other : getAllUsers()) {
                if (other instanceof AdminStaff && other.isActive()) admins++;
            }
            if (admins <= 1) return false;
        }
        if (hasUserHistory(userID)) return deactivateUser(userID);
        String file = detailFileFor(user.getRole());
        ArrayList<String> users = FileManager.readAll("users.txt");
        ArrayList<String> details = FileManager.readAll(file);
        users.removeIf(line -> FileManager.splitLine(line)[0].equals(userID));
        details.removeIf(line -> FileManager.splitLine(line)[0].equals(userID));
        return FileManager.writePair("users.txt", users, file, details);
    }

    public boolean hasUserHistory(String userID) {
        // Only ID columns are checked, never names or free-text notes.
        String[] files = {"doctors.txt", "shifts.txt", "appointments.txt", "consultations.txt",
                "prescriptions.txt", "servicerequests.txt", "bills.txt", "ratings.txt", "wardallocations.txt"};
        int[][] columns = {{2}, {1}, {1, 2}, {2, 3}, {2, 3}, {3}, {2}, {1, 3}, {2}};
        for (int i = 0; i < files.length; i++) {
            for (String line : FileManager.readAll(files[i])) {
                String[] fields = FileManager.splitLine(line);
                for (int column : columns[i]) {
                    if (fields.length > column && fields[column].equals(userID)) return true;
                }
            }
        }
        return false;
    }

    // Keep the record when other records still refer to this user.
    public boolean deactivateUser(String userID) {
        User user = getUserByID(userID);
        if (user == null) {
            return false;
        }

        if (user instanceof AdminStaff && user.isActive()) {
            int activeAdmins = 0;
            for (User other : getAllUsers()) {
                if (other instanceof AdminStaff && other.isActive()) activeAdmins++;
            }
            if (activeAdmins <= 1) return false;
        }
        user.setStatus("INACTIVE");
        return FileManager.update("users.txt", userID, user.toFileString());
    }

    // Builds the correct User subclass from one users.txt line plus the extra details in that role's own file.
    private User buildUser(String[] fields) {
        String userID = fields[0];
        String username = fields[1];
        String password = fields[2];
        String fullName = fields[3];
        String email = fields[4];
        String phone = fields[5];
        String role = fields[6];
        String status = fields[7];

        if (role.equals("Admin Staff")) {
            String[] extra = findRecord("admins.txt", userID);
            String position = "";
            if (extra != null) {
                position = extra[1];
            }
            return new AdminStaff(userID, username, password, fullName,
                                  email, phone, status, position);

        } else if (role.equals("Medical Manager")) {
            String[] extra = findRecord("managers.txt", userID);
            String departmentID = "";
            if (extra != null) {
                departmentID = extra[1];
            }
            return new MedicalManager(userID, username, password, fullName,
                                      email, phone, status, departmentID);

        } else if (role.equals("Doctor")) {
            String[] extra = findRecord("doctors.txt", userID);
            String specialtyID = "";
            String managerID = "";
            if (extra != null) {
                specialtyID = extra[1];
                managerID = extra[2];
            }
            return new Doctor(userID, username, password, fullName,
                              email, phone, status, specialtyID, managerID);

        } else if (role.equals("Patient")) {
            String[] extra = findRecord("patients.txt", userID);
            String dateOfBirth = "";
            String gender = "";
            String bloodType = "";
            String insuranceID = "";
            if (extra != null) {
                dateOfBirth = extra[1];
                gender = extra[2];
                bloodType = extra[3];
                insuranceID = extra[4];
            }
            return new Patient(userID, username, password, fullName,
                               email, phone, status, dateOfBirth,
                               gender, bloodType, insuranceID);
        }

        return null;
    }

    // Finds one record in a file by its user ID.
    private String[] findRecord(String fileName, String userID) {
        ArrayList<String> lines = FileManager.readAll(fileName);

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            int required = fileName.equals("patients.txt") ? 5
                    : fileName.equals("doctors.txt") ? 3 : 2;
            if (fields[0].equals(userID)) {
                if (fields.length < required) {
                    throw new IllegalStateException("Incomplete record in " + fileName + ": " + userID);
                }
                return fields;
            }
        }

        return null;
    }

    // Returns the file that stores the extra details for a role.
    private String detailFileFor(String role) {
        if (role.equals("Admin Staff")) {
            return "admins.txt";
        } else if (role.equals("Medical Manager")) {
            return "managers.txt";
        } else if (role.equals("Doctor")) {
            return "doctors.txt";
        } else {
            return "patients.txt";
        }
    }

    // Builds the line that goes into the role's own file.
    private String detailLineFor(User user) {
        String role = user.getRole();

        if (role.equals("Admin Staff")) {
            AdminStaff admin = (AdminStaff) user;
            return admin.getUserID() + "|" + admin.getPosition();

        } else if (role.equals("Medical Manager")) {
            MedicalManager manager = (MedicalManager) user;
            return manager.getUserID() + "|" + manager.getDepartmentID();

        } else if (role.equals("Doctor")) {
            Doctor doctor = (Doctor) user;
            return doctor.getUserID() + "|" + doctor.getSpecialtyID()
                 + "|" + doctor.getManagerID();

        } else {
            Patient patient = (Patient) user;
            return patient.getUserID() + "|" + patient.getDateOfBirth()
                 + "|" + patient.getGender() + "|" + patient.getBloodType()
                 + "|" + patient.getInsuranceID();
        }
    }
    private boolean validUser(User user) {
        if (user == null || !Validator.isNotEmpty(user.getUsername())
                || !Validator.isValidPassword(user.getPassword())
                || !Validator.isNotEmpty(user.getFullName())
                || !Validator.isValidEmail(user.getEmail()) || !Validator.isValidPhone(user.getPhone())) return false;
        String[] common = {user.getUserID(), user.getUsername(), user.getFullName()};
        for (String value : common) {
            if (!Validator.hasNoDelimiter(value) || value.contains("\n") || value.contains("\r")) return false;
        }
        HospitalManager departments = new HospitalManager();
        if (user instanceof Doctor) {
            Doctor doctor = (Doctor) user;
            User manager = getUserByID(doctor.getManagerID());
            return departments.getSpecialtyByID(doctor.getSpecialtyID()) != null
                    && manager instanceof MedicalManager;
        }
        if (user instanceof MedicalManager) {
            return departments.getDepartmentByID(((MedicalManager) user).getDepartmentID()) != null;
        }
        if (user instanceof Patient) {
            Patient patient = (Patient) user;
            String insurance = patient.getInsuranceID();
            return Validator.isValidDate(patient.getDateOfBirth())
                    && !java.time.LocalDate.parse(patient.getDateOfBirth()).isAfter(java.time.LocalDate.now())
                    && Validator.isNotEmpty(patient.getGender()) && Validator.hasNoDelimiter(patient.getGender())
                    && Validator.isNotEmpty(patient.getBloodType()) && Validator.hasNoDelimiter(patient.getBloodType())
                    && (insurance.isEmpty() || new HospitalManager().getInsuranceByID(insurance) != null);
        }
        return user instanceof AdminStaff && Validator.isNotEmpty(((AdminStaff) user).getPosition())
                && Validator.hasNoDelimiter(((AdminStaff) user).getPosition());
    }

    // Login
    // Returns the logged in user, or null if the login failed.
    public User login(String username, String password) {
        ArrayList<String> lines = FileManager.readAll("users.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));

            // skip any line that does not have all 8 fields
            if (fields.length < 8) {
                continue;
            }

            if (fields[1].equals(username) && fields[2].equals(password)) {
                // a deactivated user is not allowed to log in
                if (!fields[7].equals("ACTIVE")) {
                    return null;
                }

                UserManager userManager = new UserManager();
                return userManager.getUserByID(fields[0]);
            }
        }

        return null;   // no matching username and password
    }
}
