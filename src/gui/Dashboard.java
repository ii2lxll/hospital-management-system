package gui;

import java.awt.*;
import javax.swing.*;
import model.User;

public class Dashboard extends JFrame {
    public Dashboard(User user) {
        JPanel menu = new JPanel(new GridLayout(0, 1, 8, 8));
        menu.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        menu.add(new JLabel("Welcome, " + user.getFullName() + " (" + user.getRole() + ")"));
        switch (user.getRole()) {
            case "Admin Staff":
                menu.add(Ui.button("Users and Doctor Assignments", () -> new AccountWindow(user)));
                menu.add(Ui.button("Assets, Rates and Insurance", () -> new HospitalWindow()));
                menu.add(Ui.button("Service Requests and Billing", () -> new BillingWindow()));
                break;
            case "Medical Manager":
                menu.add(Ui.button("Departments, Specialties and Assessments", () -> new ManagerWindow()));
                menu.add(Ui.button("Doctor Shift Roster", () -> new ScheduleWindow(user)));
                menu.add(Ui.button("Hospital and Revenue Reports", () -> ManagerWindow.report(this, user)));
                break;
            case "Doctor":
                menu.add(Ui.button("My Appointments", () -> new ScheduleWindow(user)));
                menu.add(Ui.button("Consultations and Clinical Records", () -> new ClinicalWindow(user)));
                break;
            case "Patient":
                menu.add(Ui.button("Book and Manage Appointments", () -> new ScheduleWindow(user)));
                menu.add(Ui.button("My Records and Feedback", () -> new PatientWindow(user)));
                break;
            default: throw new IllegalArgumentException("Unknown role.");
        }
        if (!user.getRole().equals("Admin Staff")) {
            menu.add(Ui.button("Edit My Profile", () -> AccountWindow.profile(this, user)));
        }
        menu.add(Ui.button("Logout", () -> {
            for (Window window : Window.getWindows()) window.dispose();
            new LoginFrame();
        }));
        Ui.open(this, user.getDashboardTitle(), menu);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }
}
