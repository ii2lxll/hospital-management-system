package model;

import service.Validator;

// A booking that links one patient and one doctor to a date and a time.
public class Appointment {
    public static final String BOOKED = "BOOKED";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";

    private String appointmentID;
    private String patientID;
    private String doctorID;
    private String appointmentDate;   // yyyy-MM-dd
    private String startTime;         // HH:mm
    private String status;

    // Used when a patient books a new appointment.
    public Appointment(String appointmentID, String patientID, String doctorID,
                       String appointmentDate, String startTime) {
        this.appointmentID = appointmentID;
        this.patientID = patientID;
        this.doctorID = doctorID;
        this.appointmentDate = appointmentDate;
        this.startTime = startTime;
        this.status = BOOKED;
    }

    // Overloaded constructor, used when a line is read back from appointments.txt and the status is already known.
    public Appointment(String appointmentID, String patientID, String doctorID,
                       String appointmentDate, String startTime, String status) {
        this.appointmentID = appointmentID;
        this.patientID = patientID;
        this.doctorID = doctorID;
        this.appointmentDate = appointmentDate;
        this.startTime = startTime;
        this.status = status;
    }

    // there is no setAppointmentID() on purpose: an ID must never change
    public String getAppointmentID()   { return appointmentID; }
    public String getPatientID()       { return patientID; }
    public String getDoctorID()        { return doctorID; }
    public String getAppointmentDate() { return appointmentDate; }
    public String getStartTime()       { return startTime; }
    public String getStatus()          { return status; }

    public boolean isBooked()    { return status.equals(BOOKED); }
    public boolean isCancelled() { return status.equals(CANCELLED); }
    public boolean isCompleted() { return status.equals(COMPLETED); }

    // The patient cancels the booking.
    public boolean cancel() {
        if (status.equals(CANCELLED) || status.equals(COMPLETED)) {
            return false;
        }

        this.status = CANCELLED;
        return true;
    }

    // The patient moves the booking to a different date or time.
    public boolean reschedule(String newDate, String newTime) {
        if (!status.equals(BOOKED)) {
            return false;
        }
        if (!Validator.isValidDate(newDate) || !Validator.isValidTime(newTime)) {
            return false;
        }

        this.appointmentDate = newDate.trim();
        this.startTime = newTime.trim();
        return true;
    }

    // The doctor's consultation finishes the appointment.
    public boolean markAsCompleted() {
        if (!status.equals(BOOKED)) {
            return false;
        }

        this.status = COMPLETED;
        return true;
    }

    // Builds one line for appointments.txt.
    public String toFileString() {
        return appointmentID + "|" + patientID + "|" + doctorID + "|"
             + appointmentDate + "|" + startTime + "|" + status;
    }
}
