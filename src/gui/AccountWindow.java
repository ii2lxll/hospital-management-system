package gui;

import java.awt.Component;
import javax.swing.*;
import model.*;
import service.*;

// Admin account management, patient registration and personal profile editing.
public class AccountWindow extends JFrame {
    private UserManager users = new UserManager();
    private Ui.Table table = new Ui.Table("ID", "Username", "Name", "Role", "Status");

    public AccountWindow(User loggedIn) {
        table.reload = () -> {
            for (User u : users.getAllUsers()) table.row(u.getUserID(), u.getUsername(), u.getFullName(), u.getRole(), u.getStatus());
        };
        table.action("Add", () -> {
            String role = (String) JOptionPane.showInputDialog(this, "Account type", "Add User",
                    JOptionPane.PLAIN_MESSAGE, null, new String[]{"Admin Staff", "Medical Manager", "Doctor", "Patient"}, "Patient");
            if (role != null) edit(this, null, role);
            table.refresh();
        });
        table.action("Edit / Assign Doctor", () -> {
            User user = users.getUserByID(table.selectedID());
            edit(this, user, user.getRole()); table.refresh();
        });
        table.action("Delete", () -> {
            String id = table.selectedID();
            Ui.require(!id.equals(loggedIn.getUserID()), "You cannot delete your own account while logged in.");
            String message = users.hasUserHistory(id)
                    ? "This account has linked records. Delete access by making it inactive and retain its history?"
                    : "Permanently delete this unused account?";
            if (Ui.confirm(this, message)) {
                Ui.require(users.deleteUser(id), "Cannot delete the last active administrator.");
                table.refresh();
            }
        });
        table.action("Reactivate", () -> {
            User user = users.getUserByID(table.selectedID());
            user.setStatus("ACTIVE");
            Ui.require(users.updateUser(user), "Could not reactivate the account. Check its role details.");
            table.refresh();
        });
        table.action("Deactivate", () -> {
            String id = table.selectedID();

            Ui.require(!id.equals(loggedIn.getUserID()),
                    "You cannot deactivate your own account while logged in.");

            User user = users.getUserByID(id);
            Ui.require(user != null, "Account not found.");
            Ui.require(user.isActive(), "This account is already inactive.");

            if (Ui.confirm(this, "Deactivate this account? Its records will be kept.")) {
                Ui.require(users.deactivateUser(id),
                        "Could not deactivate the account. The last active administrator must remain active.");
                table.refresh();
            }
        });
        table.refresh(); Ui.open(this, "User Accounts", table);
    }

    public static void register(Component owner) { edit(owner, null, "Patient"); }

    private static void edit(Component owner, User old, String role) {
        UserManager users = new UserManager();
        HospitalManager hospital = new HospitalManager();
        Ui.Form f = new Ui.Form();
        JTextField username = f.field("Username", old == null ? "" : old.getUsername());
        username.setEditable(old == null);
        JPasswordField password = f.password(old == null ? "Password" : "New password (blank to keep)");
        JTextField name = f.field("Full name", old == null ? "" : old.getFullName());
        JTextField email = f.field("Email", old == null ? "" : old.getEmail());
        JTextField phone = f.field("Phone", old == null ? "" : old.getPhone());
        JTextField position = null, dob = null;
        JComboBox<String> department = null, specialty = null, manager = null, gender = null, blood = null, insurance = null;
        if (role.equals("Admin Staff")) position = f.field("Position", old == null ? "" : ((AdminStaff)old).getPosition());
        if (role.equals("Medical Manager")) {
            department = f.choice("Department");
            for (Row d : hospital.getAllDepartments()) department.addItem(d.text("departmentID") + " - " + d.text("departmentName"));
            if (old != null) Ui.selectID(department, ((MedicalManager)old).getDepartmentID());
        }
        if (role.equals("Doctor")) {
            specialty = f.choice("Specialty"); manager = f.choice("Medical manager");
            for (Row s : hospital.getAllSpecialties()) specialty.addItem(s.text("specialtyID") + " - " + s.text("specialtyName"));
            for (User u : users.getAllUsers()) if (u instanceof MedicalManager && u.isActive()) manager.addItem(u.getUserID() + " - " + u.getFullName());
            if (old != null) { Ui.selectID(specialty, ((Doctor)old).getSpecialtyID()); Ui.selectID(manager, ((Doctor)old).getManagerID()); }
        }
        if (role.equals("Patient")) {
            Patient patient = (Patient)old;
            dob = f.field("Date of birth (yyyy-MM-dd)", old == null ? "" : patient.getDateOfBirth());
            gender = f.choice("Gender", "Male", "Female", "Other");
            blood = f.choice("Blood group", "Unknown", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
            insurance = insuranceChoices(f);
            if (old != null) { gender.setSelectedItem(patient.getGender()); blood.setSelectedItem(patient.getBloodType()); Ui.selectID(insurance, patient.getInsuranceID()); }
        }
        // These final references are used by the Save button's action.
        final JTextField pos = position, birth = dob;
        final JComboBox<String> dep = department, spec = specialty, mgr = manager, sex = gender, group = blood, ins = insurance;
        f.save(owner, old == null ? "Register " + role : "Edit " + old.getUserID(), () -> {
            String pass = new String(password.getPassword());
            if (pass.isEmpty() && old != null) pass = old.getPassword();
            Ui.require(Validator.isValidPassword(pass), "Password: at least six characters, no whitespace or |.");
            Ui.require(Validator.isValidEmail(Ui.text(email)), "Enter a valid email.");
            Ui.require(Validator.isValidPhone(Ui.text(phone)), "Phone must contain 9–12 digits.");
            String login = Ui.required(username, "Username"), fullName = Ui.required(name, "Full name");
            Ui.require(!login.matches(".*\\s.*"), "Username cannot contain spaces.");
            String id = old == null ? users.generateUserID(role) : old.getUserID();
            String status = old == null ? "ACTIVE" : old.getStatus();
            User user;
            if (role.equals("Admin Staff")) user = new AdminStaff(id, login, pass, fullName, Ui.text(email), Ui.text(phone), status, Ui.required(pos, "Position"));
            else if (role.equals("Medical Manager")) user = new MedicalManager(id, login, pass, fullName, Ui.text(email), Ui.text(phone), status, Ui.id(dep));
            else if (role.equals("Doctor")) user = new Doctor(id, login, pass, fullName, Ui.text(email), Ui.text(phone), status, Ui.id(spec), Ui.id(mgr));
            else user = new Patient(id, login, pass, fullName, Ui.text(email), Ui.text(phone), status, Ui.date(birth), Ui.selected(sex), Ui.selected(group), Ui.id(ins));
            Ui.require(old == null ? users.addUser(user) : users.updateUser(user), "Could not save. Check for a duplicate username, future birth date, or missing role details.");
        });
    }

    public static JComboBox<String> insuranceChoices(Ui.Form form) {
        JComboBox<String> box = form.choice("Insurance", "(none)");
        for (Row i : new HospitalManager().getAllInsurance()) box.addItem(i.text("insuranceID") + " - " + i.text("providerName") + (i.text("status").equals("ACTIVE") ? "" : " (inactive)"));
        return box;
    }

    public static void profile(Component owner, User loggedIn) {
        UserManager users = new UserManager();
        User user = users.getUserByID(loggedIn.getUserID());
        Ui.Form f = new Ui.Form();
        JTextField name = f.field("Name", user.getFullName()), email = f.field("Email", user.getEmail()), phone = f.field("Phone", user.getPhone());
        JPasswordField password = f.password("New password (blank to keep)");
        JComboBox<String> insurance = user instanceof Patient ? insuranceChoices(f) : null;
        JComboBox<String> blood = user instanceof Patient ? f.choice("Blood group", "Unknown", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-") : null;
        if (user instanceof Patient) { Ui.selectID(insurance, ((Patient)user).getInsuranceID()); blood.setSelectedItem(((Patient)user).getBloodType()); }
        f.save(owner, "My Profile", () -> {
            Ui.require(user.setFullName(Ui.required(name, "Name")), "Invalid name.");
            Ui.require(user.setEmail(Ui.text(email)), "Invalid email.");
            Ui.require(user.setPhone(Ui.text(phone)), "Phone must contain 9–12 digits.");
            String pass = new String(password.getPassword());
            Ui.require(pass.isEmpty() || user.setPassword(pass), "Invalid password.");
            if (user instanceof Patient) { ((Patient)user).setInsuranceID(Ui.id(insurance)); ((Patient)user).setBloodType(Ui.selected(blood)); }
            Ui.require(users.updateUser(user), "Could not save your profile.");
        });
    }
}
