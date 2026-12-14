package ems.exception;

/** Base checked exception for business-rule failures in the EMS. */
public class EmployeeException extends Exception {
    public EmployeeException(String message) {
        super(message);
    }
}
