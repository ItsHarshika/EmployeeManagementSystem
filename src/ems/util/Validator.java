package ems.util;

import ems.exception.InvalidInputException;
import java.util.regex.Pattern;

/** Central place for all input validation rules. */
public final class Validator {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,49}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^[6-9]\\d{9}$");

    private Validator() {}

    public static String requireNonBlank(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidInputException(field + " cannot be empty.");
        }
        return value.trim();
    }

    public static String name(String value) {
        String v = requireNonBlank(value, "Name");
        if (!NAME.matcher(v).matches()) {
            throw new InvalidInputException("Name must be 2-50 letters (spaces, . ' - allowed).");
        }
        return v;
    }

    public static String email(String value) {
        String v = requireNonBlank(value, "Email").toLowerCase();
        if (!EMAIL.matcher(v).matches()) {
            throw new InvalidInputException("Invalid email format.");
        }
        return v;
    }

    public static String phone(String value) {
        String v = requireNonBlank(value, "Phone");
        if (!PHONE.matcher(v).matches()) {
            throw new InvalidInputException("Phone must be a 10-digit number starting with 6-9.");
        }
        return v;
    }

    public static double positive(double value, String field) {
        if (Double.isNaN(value) || value <= 0) {
            throw new InvalidInputException(field + " must be greater than 0.");
        }
        return value;
    }

    public static double nonNegative(double value, String field) {
        if (Double.isNaN(value) || value < 0) {
            throw new InvalidInputException(field + " cannot be negative.");
        }
        return value;
    }

    public static int nonNegative(int value, String field) {
        if (value < 0) {
            throw new InvalidInputException(field + " cannot be negative.");
        }
        return value;
    }
}
