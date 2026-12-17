package service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public class Validator {
    // Validator
    public static boolean isNotEmpty(String text) {
        return text != null && !text.trim().isEmpty();
    }

    // A pipe separates fields in the text files.
    public static boolean hasNoDelimiter(String text) {
        return text != null && !text.contains("|");
    }

    public static boolean isValidEmail(String email) {
        return isNotEmpty(email) && hasNoDelimiter(email)
                && email.trim().matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+");
    }

    public static boolean isValidPhone(String phone) {
        return isNotEmpty(phone) && phone.trim().matches("[0-9]{9,12}");
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6
                && hasNoDelimiter(password) && !password.matches("(?s).*\\s.*");
    }

    public static boolean isInteger(String text) {
        if (!isNotEmpty(text)) return false;
        try {
            Integer.parseInt(text.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isDouble(String text) {
        if (!isNotEmpty(text)) return false;
        try {
            return Double.isFinite(Double.parseDouble(text.trim()));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isPositiveDouble(String text) {
        return isDouble(text) && Double.parseDouble(text.trim()) > 0;
    }

    public static boolean isValidDate(String date) {
        if (date == null || !date.trim().matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            return false;
        }
        try {
            int year = LocalDate.parse(date.trim()).getYear();
            return year >= 1900 && year <= 2100;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    public static boolean isValidTime(String time) {
        if (time == null || !time.trim().matches("[0-9]{2}:[0-9]{2}")) {
            return false;
        }
        try {
            LocalTime.parse(time.trim());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    public static boolean isInRange(int value, int min, int max) {
        return value >= min && value <= max;
    }

    public static boolean isInRange(double value, double min, double max) {
        return Double.isFinite(value) && value >= min && value <= max;
    }
}
