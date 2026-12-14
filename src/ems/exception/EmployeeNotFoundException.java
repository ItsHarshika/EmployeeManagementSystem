package ems.exception;

public class EmployeeNotFoundException extends EmployeeException {
    public EmployeeNotFoundException(String id) {
        super("No employee found with ID: " + id);
    }
}
