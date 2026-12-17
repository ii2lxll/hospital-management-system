package model;

import java.util.ArrayList;
import service.Validator;

// One doctor's working period on one date.
public class Shift {
    // the agreed slot length for the whole system, kept in one place
    public static final int SLOT_MINUTES = 30;

    private String shiftID;
    private String doctorID;
    private String shiftDate;    // yyyy-MM-dd
    private String startTime;    // HH:mm
    private String endTime;      // HH:mm
    private String roomID;       // may be empty if no room is assigned yet

    public Shift(String shiftID, String doctorID, String shiftDate,
                 String startTime, String endTime, String roomID) {
        this.shiftID = shiftID;
        this.doctorID = doctorID;
        this.shiftDate = shiftDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.roomID = roomID;
    }

    // there is no setShiftID() on purpose: an ID must never change
    public String getShiftID()   { return shiftID; }
    public String getDoctorID()  { return doctorID; }
    public String getShiftDate() { return shiftDate; }
    public String getStartTime() { return startTime; }
    public String getEndTime()   { return endTime; }
    public String getRoomID()    { return roomID; }

    // Builds the list of consultation slots inside this shift.
    public ArrayList<String> generateSlots(int minutes) {
        ArrayList<String> slots = new ArrayList<>();

        if (minutes <= 0) {
            return slots;
        }
        if (!Validator.isValidTime(startTime) || !Validator.isValidTime(endTime)) {
            return slots;
        }

        int start = toMinutes(startTime);
        int end = toMinutes(endTime);

        if (end <= start) {
            return slots;
        }

        int current = start;
        while (current + minutes <= end) {
            slots.add(toTimeText(current));
            current = current + minutes;
        }

        return slots;
    }

    // Checks whether a time falls inside this shift.
    public boolean coversTime(String time) {
        if (!Validator.isValidTime(time)) {
            return false;
        }
        if (!Validator.isValidTime(startTime) || !Validator.isValidTime(endTime)) {
            return false;
        }

        // the times are always "HH:mm" so they can be compared as text
        return time.compareTo(startTime) >= 0 && time.compareTo(endTime) < 0;
    }

    // Turns "09:30" into 570 minutes after midnight.
    private int toMinutes(String time) {
        int hours = Integer.parseInt(time.substring(0, 2));
        int mins = Integer.parseInt(time.substring(3, 5));
        return hours * 60 + mins;
    }

    // Turns 570 back into "09:30" with the leading zero.
    private String toTimeText(int totalMinutes) {
        int hours = totalMinutes / 60;
        int mins = totalMinutes % 60;

        String hourText = "" + hours;
        if (hours < 10) {
            hourText = "0" + hours;
        }

        String minText = "" + mins;
        if (mins < 10) {
            minText = "0" + mins;
        }

        return hourText + ":" + minText;
    }
}
