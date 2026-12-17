package gui;

import javax.swing.*;
import model.*;
import service.*;

public class PatientWindow extends JFrame {
    private User patient;
    private ClinicalManager clinical = new ClinicalManager();
    private ScheduleManager schedule = new ScheduleManager();
    private Ui.Table history = new Ui.Table("Consultation", "Date", "Doctor", "Diagnosis");
    private Ui.Table prescriptions = new Ui.Table("Prescription", "Date", "Doctor", "Instructions");
    private Ui.Table bills = new Ui.Table("Bill", "Appointment", "Base", "Services", "Discount", "Total (RM)", "Status");
    private Ui.Table ratings = new Ui.Table("Rating", "Target", "Target ID", "Score", "Comment", "Date");

    public PatientWindow(User patient) {
        this.patient = patient;
        history.reload = () -> {
            for (Row c : clinical.getConsultationsByPatient(patient.getUserID())) {
                history.row(c.text("consultationID"), c.text("consultationDate"), c.text("doctorID"), c.text("diagnosis"));
            }
        };
        prescriptions.reload = () -> {
            for (Prescription p : clinical.getPrescriptionsByPatient(patient.getUserID())) {
                prescriptions.row(p.getPrescriptionID(), p.getIssueDate(), p.getDoctorID(), p.getInstructions());
            }
        };
        bills.reload = () -> {
            for (Bill b : new FinanceManager().getAllBills()) {
                if (b.getPatientID().equals(patient.getUserID())) bills.row(b.getBillID(), b.getAppointmentID(), b.getBaseRate(), b.getServiceCharges(), b.getInsuranceDiscount(), String.format("%.2f", b.calculateTotal()), b.getStatus());
            }
        };
        ratings.reload = () -> {
            for (Rating r : schedule.getRatingsByPatient(patient.getUserID())) {
                ratings.row(r.getRatingID(), r.getTargetType(), r.getTargetID(), r.getScore(), r.getComment(), r.getRatingDate());
            }
        };
        history.action("Details", () -> Ui.showText(this, "Medical History", ClinicalWindow.history(clinical.getConsultationByID(history.selectedID()))));
        prescriptions.action("Medicines", () -> Ui.showText(this, "Prescription", ClinicalWindow.prescriptionText(clinical.getPrescriptionByID(prescriptions.selectedID()))));
        ratings.action("Rate a Completed Visit", () -> rate());
        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Medical History", history); tabs.add("Prescriptions", prescriptions); tabs.add("Bills", bills); tabs.add("Feedback", ratings);
        for (Ui.Table table : new Ui.Table[]{history, prescriptions, bills, ratings}) { table.action("Refresh", () -> table.refresh()); table.refresh(); }
        Ui.open(this, "My Records", tabs);
    }

    private void rate() {
        Ui.Form f = new Ui.Form();
        JComboBox<String> visit = f.choice("Completed visit");
        for (Appointment a : schedule.getAppointmentsByPatient(patient.getUserID())) if (a.getStatus().equals(Appointment.COMPLETED)) visit.addItem(a.getAppointmentID() + " - " + a.getDoctorID() + " - " + a.getAppointmentDate());
        JComboBox<String> target = f.choice("Rate", "DOCTOR", "CLINIC"), score = f.choice("Score", "5", "4", "3", "2", "1");
        JTextField comment = f.field("Comment", "");
        f.save(this, "Patient Feedback", () -> {
            Appointment a = schedule.getAppointmentByID(Ui.id(visit));
            Ui.require(a != null && a.getPatientID().equals(patient.getUserID()) && a.getStatus().equals(Appointment.COMPLETED), "Select one of your completed visits.");
            String type = Ui.selected(target), id = type.equals("DOCTOR") ? a.getDoctorID() : a.getAppointmentID();
            Rating r = new Rating(schedule.generateRatingID(), patient.getUserID(), type, id,
                    Integer.parseInt(Ui.selected(score)), Ui.required(comment, "Comment"), java.time.LocalDate.now().toString());
            Ui.require(schedule.addRating(r), "Could not save. You may have already rated this clinic visit.");
        });
        ratings.refresh();
    }
}
