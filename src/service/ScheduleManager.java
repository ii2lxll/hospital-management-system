package service;

import java.util.ArrayList;
import model.Appointment;
import model.Rating;
import model.Shift;

public class ScheduleManager {
    // Appointments
    

    public ArrayList<Appointment> getAllAppointments() {
        ArrayList<Appointment> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("appointments.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 6) {
                continue;
            }
            list.add(new Appointment(f[0], f[1], f[2], f[3], f[4], f[5]));
        }

        return list;
    }

    public Appointment getAppointmentByID(String appointmentID) {
        ArrayList<Appointment> list = getAllAppointments();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getAppointmentID().equals(appointmentID)) {
                return list.get(i);
            }
        }

        return null;
    }

    public ArrayList<Appointment> getAppointmentsByPatient(String patientID) {
        ArrayList<Appointment> result = new ArrayList<>();
        ArrayList<Appointment> all = getAllAppointments();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getPatientID().equals(patientID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    public ArrayList<Appointment> getAppointmentsByDoctor(String doctorID) {
        ArrayList<Appointment> result = new ArrayList<>();
        ArrayList<Appointment> all = getAllAppointments();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getDoctorID().equals(doctorID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    // The doctor's appointments that are still BOOKED.
    public ArrayList<Appointment> getBookedAppointmentsByDoctor(String doctorID) {
        ArrayList<Appointment> result = new ArrayList<>();
        ArrayList<Appointment> all = getAppointmentsByDoctor(doctorID);

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).isBooked()) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    public String generateAppointmentID() {
        return FileManager.nextID("APP", "appointments.txt");
    }

    // Checks whether a doctor already has that time taken on that date.
    public boolean isSlotTaken(String doctorID, String date, String time) {
        ArrayList<Appointment> all = getAllAppointments();

        for (Appointment a : all) {

            if (a.getDoctorID().equals(doctorID)
                    && a.getAppointmentDate().equals(date)
                    && a.getStartTime().equals(time)
                    && !a.isCancelled()) {
                return true;
            }
        }

        return false;
    }

    // The times a patient can actually book with this doctor on this date.
    public ArrayList<String> getAvailableSlots(String doctorID, String date) {
        ArrayList<String> available = new ArrayList<>();
        model.User doctor = new UserManager().getUserByID(doctorID);
        if (!(doctor instanceof model.Doctor) || !doctor.isActive() || !Validator.isValidDate(date)) return available;
        ArrayList<Shift> shifts = getShiftsByDoctor(doctorID, date);

        for (int i = 0; i < shifts.size(); i++) {
            ArrayList<String> slots = shifts.get(i).generateSlots(Shift.SLOT_MINUTES);

            for (String slot : slots) {

                if (!isFutureSlot(date, slot) || isSlotTaken(doctorID, date, slot)) {
                    continue;
                }
                if (available.contains(slot)) {
                    continue;   // two shifts should never overlap, but just in case
                }

                available.add(slot);
            }
        }

        return available;
    }

    // Books an appointment.
    public boolean addAppointment(Appointment a) {
        model.User patient = new UserManager().getUserByID(a.getPatientID());
        if (!(patient instanceof model.Patient) || !patient.isActive() || !a.isBooked()
                || patientHasOverlap(a.getPatientID(), a.getAppointmentDate(), a.getStartTime(), "")) return false;
        if (getAppointmentByID(a.getAppointmentID()) != null) {
            return false;
        }

        ArrayList<String> available =
                getAvailableSlots(a.getDoctorID(), a.getAppointmentDate());

        if (!available.contains(a.getStartTime())) {
            return false;
        }

        return FileManager.append("appointments.txt", a.toFileString());
    }

    public boolean updateAppointment(Appointment a) {
        return FileManager.update("appointments.txt", a.getAppointmentID(), a.toFileString());
    }

    // Cancels a booking and saves it.
    public boolean cancelAppointment(String appointmentID) {
        Appointment a = getAppointmentByID(appointmentID);
        if (a == null) {
            return false;
        }
        if (!a.cancel()) {
            return false;
        }

        return updateAppointment(a);
    }

    // Moves a booking to a new date and time.
    public boolean rescheduleAppointment(String appointmentID, String newDate, String newTime) {
        Appointment a = getAppointmentByID(appointmentID);
        if (a == null) {
            return false;
        }
        if (!a.isBooked()) {
            return false;
        }

        if (!isFutureSlot(newDate, newTime)
                || patientHasOverlap(a.getPatientID(), newDate, newTime, appointmentID)) return false;
        // The current slot may be kept without conflicting with itself.
        boolean sameSlot = a.getAppointmentDate().equals(newDate)
                        && a.getStartTime().equals(newTime);

        if (!sameSlot) {
            ArrayList<String> available = getAvailableSlots(a.getDoctorID(), newDate);
            if (!available.contains(newTime)) {
                return false;
            }
        }

        if (!a.reschedule(newDate, newTime)) {
            return false;
        }

        return updateAppointment(a);
    }
    public boolean updateStatus(String appointmentID, String newStatus) {
        Appointment a = getAppointmentByID(appointmentID);
        if (a == null) {
            return false;
        }

        if (newStatus.equals(Appointment.COMPLETED)) {
            if (!a.markAsCompleted()) {
                return false;
            }
        } else if (newStatus.equals(Appointment.CANCELLED)) {
            if (!a.cancel()) {
                return false;
            }
        } else {
            return false;   // only these two changes are allowed
        }

        return updateAppointment(a);
    }
    private boolean isFutureSlot(String date, String time) {
        return Validator.isValidDate(date) && Validator.isValidTime(time)
                && java.time.LocalDateTime.parse(date + "T" + time).isAfter(java.time.LocalDateTime.now());
    }

    private boolean patientHasOverlap(String patientID, String date, String time, String skipID) {
        if (!Validator.isValidDate(date) || !Validator.isValidTime(time)) return true;
        java.time.LocalTime start = java.time.LocalTime.parse(time);
        for (Appointment other : getAppointmentsByPatient(patientID)) {
            if (other.isCancelled() || other.getAppointmentID().equals(skipID)
                    || !other.getAppointmentDate().equals(date)) continue;
            long gap = java.time.temporal.ChronoUnit.MINUTES.between(start,
                    java.time.LocalTime.parse(other.getStartTime()));
            if (Math.abs(gap) < Shift.SLOT_MINUTES) return true;
        }
        return false;
    }

    // Shifts
    // Returns every shift.
    public ArrayList<Shift> getAllShifts() {
        ArrayList<Shift> shifts = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("shifts.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            if (fields.length < 6) {
                continue;
            }
            shifts.add(new Shift(fields[0], fields[1], fields[2],
                                 fields[3], fields[4], fields[5]));
        }

        return shifts;
    }

    public Shift getShiftByID(String shiftID) {
        ArrayList<Shift> shifts = getAllShifts();

        for (int i = 0; i < shifts.size(); i++) {
            if (shifts.get(i).getShiftID().equals(shiftID)) {
                return shifts.get(i);
            }
        }

        return null;
    }

    // Returns the shifts of one doctor on one date.
    public ArrayList<Shift> getShiftsByDoctor(String doctorID, String shiftDate) {
        ArrayList<Shift> result = new ArrayList<>();
        ArrayList<Shift> shifts = getAllShifts();

        for (Shift s : shifts) {
            if (s.getDoctorID().equals(doctorID) && s.getShiftDate().equals(shiftDate)) {
                result.add(s);
            }
        }

        return result;
    }

    public String generateShiftID() {
        return FileManager.nextID("SHF", "shifts.txt");
    }

    // Checks whether a doctor already has a shift that overlaps these times on the same date.
    public boolean hasOverlap(String doctorID, String shiftDate,
                              String startTime, String endTime, String skipShiftID) {
        ArrayList<Shift> shifts = getShiftsByDoctor(doctorID, shiftDate);

        for (Shift s : shifts) {

            if (s.getShiftID().equals(skipShiftID)) {
                continue;
            }

            // they overlap when one starts before the other ends
            if (startTime.compareTo(s.getEndTime()) < 0
                    && s.getStartTime().compareTo(endTime) < 0) {
                return true;
            }
        }

        return false;
    }

    public boolean addShift(Shift shift) {
        return getShiftByID(shift.getShiftID()) == null && validShift(shift)
                && FileManager.append("shifts.txt", shiftLineFor(shift));
    }

    public boolean updateShift(Shift shift) {
        Shift old = getShiftByID(shift.getShiftID());
        return old != null && validShift(shift) && keepsBookings(old, shift)
                && FileManager.update("shifts.txt", shift.getShiftID(), shiftLineFor(shift));
    }

    public boolean deleteShift(String shiftID) {
        Shift old = getShiftByID(shiftID);
        return old != null && keepsBookings(old, null) && FileManager.delete("shifts.txt", shiftID);
    }

    private boolean validShift(Shift shift) {
        model.User doctor = new UserManager().getUserByID(shift.getDoctorID());
        if (!(doctor instanceof model.Doctor) || !doctor.isActive()
                || !Validator.isValidDate(shift.getShiftDate())
                || shift.generateSlots(Shift.SLOT_MINUTES).isEmpty()) return false;
        if (hasOverlap(shift.getDoctorID(), shift.getShiftDate(), shift.getStartTime(),
                shift.getEndTime(), shift.getShiftID())) return false;
        if (!shift.getRoomID().isEmpty()) {
            model.HospitalAsset room = new HospitalManager().getAssetByID(shift.getRoomID());
            if (!(room != null && room.getAssetType().equals("ConsultationRoom")) || !room.getStatus().equals("AVAILABLE")) return false;
            for (Shift other : getAllShifts()) {
                if (!other.getShiftID().equals(shift.getShiftID())
                        && other.getRoomID().equals(shift.getRoomID())
                        && other.getShiftDate().equals(shift.getShiftDate())
                        && shift.getStartTime().compareTo(other.getEndTime()) < 0
                        && other.getStartTime().compareTo(shift.getEndTime()) < 0) return false;
            }
        }
        return true;
    }

    private boolean keepsBookings(Shift old, Shift replacement) {
        for (model.Appointment appointment : getAppointmentsByDoctor(old.getDoctorID())) {
            if (!appointment.isBooked() || !appointment.getAppointmentDate().equals(old.getShiftDate())
                    || !old.coversTime(appointment.getStartTime())) continue;
            if (replacement == null || !replacement.getDoctorID().equals(old.getDoctorID())
                    || !replacement.getShiftDate().equals(old.getShiftDate())
                    || !replacement.generateSlots(Shift.SLOT_MINUTES).contains(appointment.getStartTime())) return false;
        }
        return true;
    }

    private String shiftLineFor(Shift shift) {
        return shift.getShiftID() + "|" + shift.getDoctorID() + "|"
             + shift.getShiftDate() + "|" + shift.getStartTime() + "|"
             + shift.getEndTime() + "|" + shift.getRoomID();
    }

    // Feedback
    public ArrayList<Rating> getAllRatings() {
        ArrayList<Rating> list = new ArrayList<>();
        ArrayList<String> lines = FileManager.readAll("ratings.txt");

        for (int i = 0; i < lines.size(); i++) {
            String[] f = FileManager.splitLine(lines.get(i));
            if (f.length < 7) {
                continue;
            }

            int score = 0;
            if (Validator.isInteger(f[4])) {
                score = Integer.parseInt(f[4]);
            }

            list.add(new Rating(f[0], f[1], f[2], f[3], score, f[5], f[6]));
        }

        return list;
    }

    public Rating getRatingByID(String ratingID) {
        ArrayList<Rating> list = getAllRatings();

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getRatingID().equals(ratingID)) {
                return list.get(i);
            }
        }

        return null;
    }

    // Everything one patient has rated.
    public ArrayList<Rating> getRatingsByPatient(String patientID) {
        ArrayList<Rating> result = new ArrayList<>();
        ArrayList<Rating> all = getAllRatings();

        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getPatientID().equals(patientID)) {
                result.add(all.get(i));
            }
        }

        return result;
    }

    // Everything submitted about one doctor, or about one visit.
    public ArrayList<Rating> getRatingsByTarget(String targetType, String targetID) {
        ArrayList<Rating> result = new ArrayList<>();
        ArrayList<Rating> all = getAllRatings();

        for (Rating r : all) {
            if (r.getTargetType().equals(targetType) && r.getTargetID().equals(targetID)) {
                result.add(r);
            }
        }

        return result;
    }

    // Checks whether this patient has already rated this visit.
    public boolean hasRatedVisit(String patientID, String appointmentID) {
        ArrayList<Rating> all = getRatingsByPatient(patientID);

        for (Rating r : all) {
            if (r.isForClinic() && r.getTargetID().equals(appointmentID)) {
                return true;
            }
        }

        return false;
    }

    public String generateRatingID() {
        return FileManager.nextID("RAT", "ratings.txt");
    }

    // Saves a rating.
    public boolean addRating(Rating r) {
        if (getRatingByID(r.getRatingID()) != null) {
            return false;
        }
        if (!Validator.isInRange(r.getScore(), Rating.MIN_SCORE, Rating.MAX_SCORE)) {
            return false;
        }
        if (!r.getTargetType().equals(Rating.DOCTOR)
                && !r.getTargetType().equals(Rating.CLINIC)) {
            return false;
        }
        if (!Validator.isNotEmpty(r.getTargetID())) {
            return false;
        }
        if (!Validator.hasNoDelimiter(r.getComment())) {
            return false;
        }
        if (!Validator.isValidDate(r.getRatingDate())) {
            return false;
        }

        // a visit can only be rated once
        if (r.isForClinic() && hasRatedVisit(r.getPatientID(), r.getTargetID())) {
            return false;
        }

        return FileManager.append("ratings.txt", ratingLineFor(r));
    }

    private String ratingLineFor(Rating r) {
        return r.getRatingID() + "|" + r.getPatientID() + "|" + r.getTargetType() + "|"
             + r.getTargetID() + "|" + r.getScore() + "|" + r.getComment() + "|"
             + r.getRatingDate();
    }
}
