package gui;

import java.time.LocalDate;
import java.util.ArrayList;
import javax.swing.*;
import model.*;
import service.*;

// All clinical work starts with a consultation selected from the doctor's own list.
public class ClinicalWindow extends JFrame {
    private User doctor;
    private ClinicalManager clinical = new ClinicalManager();
    private ScheduleManager schedule = new ScheduleManager();
    private Ui.Table visits = new Ui.Table("Consultation", "Appointment", "Patient", "Date", "Diagnosis");
    private Ui.Table labs = new Ui.Table("Request", "Patient", "Test", "Status", "Result");

    public ClinicalWindow(User doctor) {
        this.doctor = doctor;
        visits.reload = () -> {
            for (Row c : clinical.getConsultationsByDoctor(doctor.getUserID())) {
                visits.row(c.text("consultationID"), c.text("appointmentID"), c.text("patientID"), c.text("consultationDate"), c.text("diagnosis"));
            }
        };
        labs.reload = () -> {
            for (ServiceRequest r : clinical.getAllRequests()) {
                Row c = clinical.getConsultationByID(r.getConsultationID());
                if ((r != null && r.getRequestType().equals("LAB")) && c != null && c.text("doctorID").equals(doctor.getUserID())) {
                    Row result = clinical.getLabResultByRequest(r.getRequestID());
                    labs.row(r.getRequestID(), r.getPatientID(), r.getDetail(), r.getStatus(), result == null ? "" : result.text("resultValue"));
                }
            }
        };
        visits.action("New Consultation", () -> notes(null));
        visits.action("Edit Notes", () -> notes(selected()));
        visits.action("Vitals", () -> vitals(selected()));
        visits.action("Assessment", () -> assessment(selected()));
        visits.action("Prescription", () -> prescription(selected()));
        visits.action("Request Test / Scan", () -> request(selected()));
        visits.action("View Record", () -> Ui.showText(this, "Clinical Record", history(selected())));
        visits.action("Refresh", () -> visits.refresh());
        labs.action("Enter Result", () -> result());
        labs.action("Refresh", () -> labs.refresh());
        JTabbedPane tabs = new JTabbedPane(); tabs.add("Consultations", visits); tabs.add("Lab Results", labs);
        visits.refresh(); labs.refresh(); Ui.open(this, "Doctor Clinical Records", tabs);
    }

    private Row selected() {
        Row c = clinical.getConsultationByID(visits.selectedID());
        Ui.require(c != null && c.text("doctorID").equals(doctor.getUserID()), "This consultation is not available to you.");
        return c;
    }

    private void notes(Row old) {
        Ui.Form f = new Ui.Form();
        JComboBox<String> appointment = f.choice("Appointment");
        if (old == null) {
            for (Appointment a : schedule.getBookedAppointmentsByDoctor(doctor.getUserID())) appointment.addItem(a.getAppointmentID() + " - " + a.getPatientID() + " - " + a.getAppointmentDate() + " " + a.getStartTime());
            Ui.require(appointment.getItemCount() > 0, "No booked appointments. A patient must book first.");
        } else { appointment.addItem(old.text("appointmentID")); appointment.setEnabled(false); }
        JTextField notes = f.field("Clinical notes", old == null ? "" : old.text("notes"));
        JTextField diagnosis = f.field("Diagnosis / feedback", old == null ? "" : old.text("diagnosis"));
        f.save(this, "Consultation Notes", () -> {
            Appointment a = schedule.getAppointmentByID(Ui.id(appointment));
            Ui.require(a != null, "Appointment no longer exists.");
            Row c = new Row("consultationID,appointmentID,doctorID,patientID,consultationDate,notes,diagnosis", old == null ? clinical.generateConsultationID() : old.text("consultationID"),
                    a.getAppointmentID(), doctor.getUserID(), a.getPatientID(), old == null ? a.getAppointmentDate() : old.text("consultationDate"),
                    Ui.required(notes, "Notes"), Ui.required(diagnosis, "Diagnosis"));
            Ui.require(old == null ? clinical.addConsultation(c) : clinical.updateConsultation(c), "Could not save. The appointment may already be completed or cancelled.");
        });
        visits.refresh();
    }

    private void vitals(Row c) {
        Row old = clinical.getVitalSignsByConsultation(c.text("consultationID"));
        Ui.Form f = new Ui.Form();
        JTextField temperature = f.field("Temperature (C)", old == null ? "" : "" + old.number("temperature"));
        JTextField pressure = f.field("Blood pressure (e.g. 120/80)", old == null ? "" : old.text("bloodPressure"));
        JTextField pulse = f.field("Pulse per minute", old == null ? "" : "" + old.whole("pulse"));
        JTextField weight = f.field("Weight (kg)", old == null ? "" : "" + old.number("weight"));
        JTextField height = f.field("Height (cm)", old == null ? "" : "" + old.number("height"));
        f.save(this, "Vital Signs", () -> {
            String bp = Ui.required(pressure, "Blood pressure");
            Ui.require(bp.matches("[1-9][0-9]{1,2}/[1-9][0-9]{1,2}"), "Enter blood pressure as two numbers, such as 120/80.");
            Row v = new Row("recordID,consultationID,temperature,bloodPressure,pulse,weight,height", old == null ? clinical.generateVitalSignsID() : old.text("recordID"), c.text("consultationID"),
                    Ui.number(temperature, "Temperature", 20, 50), bp, Ui.whole(pulse, "Pulse", 1, 300),
                    Ui.number(weight, "Weight", 0.1, 1000), Ui.number(height, "Height", 1, 300));
            Ui.require(old == null ? clinical.addVitalSigns(v) : clinical.updateVitalSigns(v), "Could not save vital signs.");
        });
    }

    private void assessment(Row c) {
        HospitalManager hospital = new HospitalManager();
        Ui.Form f = new Ui.Form();
        JComboBox<String> type = f.choice("Assessment");
        for (Row a : hospital.getAllAssessmentTypes()) if (a.text("status").equals("ACTIVE")) type.addItem(a.text("typeID") + " - " + a.text("typeName") + " (" + a.text("unit") + ")");
        JTextField value = f.field("Reading", "");
        f.save(this, "Medical Assessment", () -> {
            Row a = hospital.getAssessmentTypeByID(Ui.id(type));
            Ui.require(a != null && a.text("status").equals("ACTIVE"), "Choose an active assessment type.");
            MedicalAssessment record = new MedicalAssessment(clinical.generateAssessmentID(), c.text("consultationID"), a.text("typeID"), Ui.number(value, "Reading", 0, 1000000), "");
            record.calculateGrade(a);
            Ui.require(clinical.addAssessment(record), "Could not save assessment.");
            JOptionPane.showMessageDialog(this, "Saved grade: " + record.getGrade());
        });
    }

    private void request(Row c) {
        Ui.Form f = new Ui.Form();
        JComboBox<String> type = f.choice("Service", "LAB", "IMAGING");
        JTextField detail = f.field("Test / scan requested", "");
        f.save(this, "Request Medical Service", () -> {
            String description = Ui.required(detail, "Test or scan name");
            String today = LocalDate.now().toString();
            ServiceRequest r;
            if (Ui.selected(type).equals("LAB")) r = new ServiceRequest("LAB", clinical.generateLabRequestID(), c.text("consultationID"), c.text("patientID"), today, ServiceRequest.PENDING, "", description);
            else r = new ServiceRequest("IMAGING", clinical.generateImagingRequestID(), c.text("consultationID"), c.text("patientID"), today, ServiceRequest.PENDING, "", description);
            Ui.require(clinical.addRequest(r), "Could not save request.");
        });
        labs.refresh();
    }

    private void result() {
        ServiceRequest r = clinical.getRequestByID(labs.selectedID());
        Ui.require(r != null && r.isApproved() && clinical.getLabResultByRequest(r.getRequestID()) == null, "Select an approved lab request without a result.");
        Ui.Form f = new Ui.Form();
        JTextField value = f.field("Result", ""), remarks = f.field("Remarks", "");
        f.save(this, "Lab Result", () -> {
            Row result = new Row("resultID,requestID,resultValue,remarks,resultDate", clinical.generateLabResultID(), r.getRequestID(), Ui.required(value, "Result"), Ui.text(remarks), LocalDate.now().toString());
            Ui.require(clinical.addLabResult(result), "Could not save result. Refresh the requests and try again.");
        });
        labs.refresh();
    }

    private void prescription(Row c) {
        ArrayList<Row> items = new ArrayList<>();
        do {
            Ui.Form itemForm = new Ui.Form();
            JComboBox<String> medicine = itemForm.choice("Medicine");
            for (Row m : clinical.getAllMedications()) medicine.addItem(m.text("medicationID") + " - " + m.text("medicationName"));
            JTextField dose = itemForm.field("Dosage", ""), duration = itemForm.field("Duration", "");
            if (!itemForm.save(this, "Add Medicine " + (items.size() + 1), () -> {
                String id = Ui.id(medicine);
                for (Row i : items) Ui.require(!i.text("medicationID").equals(id), "This medicine is already included.");
                items.add(new Row("itemID,prescriptionID,medicationID,dosage,duration", "", "", id, Ui.required(dose, "Dosage"), Ui.required(duration, "Duration")));
            })) return;
        } while (Ui.confirm(this, "Add another medicine to this prescription?"));
        Ui.Form f = new Ui.Form();
        JTextField instructions = f.field("Patient instructions", "");
        f.save(this, "Save Prescription (" + items.size() + " medicines)", () -> {
            String id = clinical.generatePrescriptionID();
            Prescription p = new Prescription(id, c.text("consultationID"), doctor.getUserID(), c.text("patientID"), LocalDate.now().toString(), Ui.required(instructions, "Instructions"));
            int next = Integer.parseInt(clinical.generateItemID().substring(3));
            for (Row item : items) {
                p.addItem(new Row("itemID,prescriptionID,medicationID,dosage,duration", String.format(java.util.Locale.ROOT, "ITM%03d", next++), id, item.text("medicationID"), item.text("dosage"), item.text("duration")));
            }
            Ui.require(clinical.addPrescription(p), "Could not save prescription.");
        });
    }

    public static String history(Row c) {
        ClinicalManager clinical = new ClinicalManager();
        HospitalManager hospital = new HospitalManager();
        StringBuilder text = new StringBuilder("Date: " + c.text("consultationDate") + "\nDoctor: " + c.text("doctorID")
                + "\nDiagnosis: " + c.text("diagnosis") + "\nNotes: " + c.text("notes") + "\n\n");
        Row v = clinical.getVitalSignsByConsultation(c.text("consultationID"));
        if (v != null) text.append("Temperature: ").append(v.number("temperature")).append(" C\nBlood pressure: ").append(v.text("bloodPressure"))
                .append("\nPulse: ").append(v.whole("pulse")).append("\nWeight: ").append(v.number("weight")).append(" kg\nHeight: ").append(v.number("height"))
                .append(" cm\nBMI: ").append(String.format("%.2f", clinicalBMI(v))).append("\n\n");
        for (MedicalAssessment a : clinical.getAssessmentsByConsultation(c.text("consultationID"))) {
            Row type = hospital.getAssessmentTypeByID(a.getAssessmentTypeID());
            text.append(type == null ? a.getAssessmentTypeID() : type.text("typeName")).append(": ").append(a.getReadingValue()).append(" — ").append(a.getGrade()).append("\n");
        }
        for (ServiceRequest r : clinical.getRequestsByConsultation(c.text("consultationID"))) {
            text.append("\n").append(r.getDetail()).append(": ").append(r.getStatus());
            Row result = clinical.getLabResultByRequest(r.getRequestID());
            if (result != null) text.append("\nResult: ").append(result.text("resultValue")).append("\nRemarks: ").append(result.text("remarks"));
        }
        return text.toString();
    }

    public static String prescriptionText(Prescription p) {
        ClinicalManager clinical = new ClinicalManager();
        StringBuilder text = new StringBuilder("Date: " + p.getIssueDate() + "\nInstructions: " + p.getInstructions() + "\n\n");
        for (Row item : p.getItems()) {
            Row m = clinical.getMedicationByID(item.text("medicationID"));
            text.append(m == null ? item.text("medicationID") : m.text("medicationName")).append("\n")
                .append(item.text("dosage")).append(" for ").append(item.text("duration")).append("\n\n");
        }
        return text.toString();
    }
    private static double clinicalBMI(Row vitals) {
        double metres = vitals.number("height") / 100;
        return metres <= 0 ? 0 : vitals.number("weight") / (metres * metres);
    }
}
