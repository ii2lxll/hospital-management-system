package gui;

import javax.swing.*;
import model.*;
import service.*;

// The same scheduling data serves managers, doctors and patients.
public class ScheduleWindow extends JFrame {
    private User user;
    private ScheduleManager schedule = new ScheduleManager();
    private UserManager users = new UserManager();
    private Ui.Table table;

    public ScheduleWindow(User user) {
        this.user = user;
        if (user instanceof MedicalManager) {
            table = new Ui.Table("Shift", "Doctor", "Date", "Start", "End", "Room");
            table.reload = () -> { for (Shift s : schedule.getAllShifts()) table.row(s.getShiftID(), s.getDoctorID(), s.getShiftDate(), s.getStartTime(), s.getEndTime(), s.getRoomID()); };
            table.action("Add Shift", () -> shift(null));
            table.action("Edit Shift", () -> shift(schedule.getShiftByID(table.selectedID())));
            table.action("Delete Shift", () -> {
                String id = table.selectedID();
                if (Ui.confirm(this, "Delete this shift?")) {
                    Ui.require(schedule.deleteShift(id), "Move or cancel its booked appointments first.");
                    table.refresh();
                }
            });
        } else {
            table = new Ui.Table("Appointment", "Patient", "Doctor", "Date", "Time", "Status");
            table.reload = () -> {
                for (Appointment a : schedule.getAllAppointments()) {
                    if ((user instanceof Patient && a.getPatientID().equals(user.getUserID()))
                            || (user instanceof Doctor && a.getDoctorID().equals(user.getUserID()))) {
                        table.row(a.getAppointmentID(), a.getPatientID(), a.getDoctorID(), a.getAppointmentDate(), a.getStartTime(), a.getStatus());
                    }
                }
            };
            if (user instanceof Patient) {
                table.action("Browse / Book", () -> booking(null));
                table.action("Reschedule", () -> booking(schedule.getAppointmentByID(table.selectedID())));
                table.action("Cancel", () -> {
                    String id = table.selectedID();
                    if (Ui.confirm(this, "Cancel this appointment?")) {
                        Ui.require(schedule.cancelAppointment(id), "Only a booked appointment can be cancelled.");
                        table.refresh();
                    }
                });
            }
        }
        table.action("Refresh", () -> table.refresh());
        table.refresh(); Ui.open(this, "Appointments and Shifts", table);
    }

    private void shift(Shift old) {
        Ui.Form f = new Ui.Form();
        JComboBox<String> doctor = f.choice("Doctor");
        for (User u : users.getAllUsers()) if (u instanceof Doctor && u.isActive()) doctor.addItem(u.getUserID() + " - " + u.getFullName());
        JTextField date = f.field("Date (yyyy-MM-dd)", old == null ? java.time.LocalDate.now().plusDays(1).toString() : old.getShiftDate());
        JTextField start = f.field("Start (HH:mm)", old == null ? "09:00" : old.getStartTime());
        JTextField end = f.field("End (HH:mm)", old == null ? "12:00" : old.getEndTime());
        if (old != null) { Ui.selectID(doctor, old.getDoctorID()); }
        f.save(this, "Doctor Shift", () -> {
            Shift s = new Shift(old == null ? schedule.generateShiftID() : old.getShiftID(), Ui.id(doctor), Ui.date(date), Ui.text(start), Ui.text(end), old == null ? "" : old.getRoomID());
            Ui.require(Validator.isValidTime(s.getStartTime()) && Validator.isValidTime(s.getEndTime()), "Times must be HH:mm.");
            Ui.require(old == null ? schedule.addShift(s) : schedule.updateShift(s), "Cannot save: check doctor/room conflicts, use at least 30 minutes, and keep existing bookings.");
        });
        table.refresh();
    }

    private void booking(Appointment old) {
        Ui.require(old == null || old.isBooked(), "Only booked appointments can be rescheduled.");
        Ui.Form search = new Ui.Form();
        JComboBox<String> doctor = search.choice("Doctor");
        for (User u : users.getAllUsers()) if (u instanceof Doctor && u.isActive()) doctor.addItem(u.getUserID() + " - " + u.getFullName());
        if (old != null) { Ui.selectID(doctor, old.getDoctorID()); doctor.setEnabled(false); }
        JTextField date = search.field("Date (yyyy-MM-dd)", old == null ? java.time.LocalDate.now().plusDays(1).toString() : old.getAppointmentDate());
        search.save(this, "Browse Free Slots", () -> {
            String doctorID = Ui.id(doctor), day = Ui.date(date);
            Ui.require(old == null || doctorID.equals(old.getDoctorID()),
                    "This doctor is inactive. Cancel this appointment and book another doctor.");
            java.util.ArrayList<String> slots = schedule.getAvailableSlots(doctorID, day);
            Ui.require(!slots.isEmpty(), "No future free slots. Choose another date or ask the manager to add a shift.");
            String time = (String) JOptionPane.showInputDialog(this, "Available 30-minute slots", "Choose a Slot",
                    JOptionPane.PLAIN_MESSAGE, null, slots.toArray(new String[0]), slots.get(0));
            if (time == null) return;
            boolean saved = old == null ? schedule.addAppointment(new Appointment(schedule.generateAppointmentID(), user.getUserID(), doctorID, day, time))
                    : schedule.rescheduleAppointment(old.getAppointmentID(), day, time);
            Ui.require(saved, "Cannot book this slot. It may be taken or overlap another appointment of yours.");
        });
        table.refresh();
    }
}
