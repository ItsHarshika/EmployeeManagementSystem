package ems.model;

import ems.exception.InvalidInputException;
import ems.util.Validator;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Abstract parent of all employee types.
 *
 * OOP concepts shown here:
 *  - Abstraction:   abstract methods getType(), calculateSalary(), extraCsv()
 *  - Encapsulation: private fields, validated setters, no public field access
 */
public abstract class Employee implements Payable, Comparable<Employee> {
    private final String id;
    private String name;
    private String email;
    private String phone;
    private Department department;
    private final LocalDate joinDate;

    protected Employee(String id, String name, String email, String phone,
                       Department department, LocalDate joinDate) {
        this.id = Validator.requireNonBlank(id, "ID");
        setName(name);
        setEmail(email);
        setPhone(phone);
        setDepartment(department);
        if (joinDate == null || joinDate.isAfter(LocalDate.now())) {
            throw new InvalidInputException("Join date cannot be empty or in the future.");
        }
        this.joinDate = joinDate;
    }

    // ---- Getters ----
    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public Department getDepartment() { return department; }
    public LocalDate getJoinDate() { return joinDate; }

    // ---- Validated setters (encapsulation) ----
    public void setName(String name) { this.name = Validator.name(name); }
    public void setEmail(String email) { this.email = Validator.email(email); }
    public void setPhone(String phone) { this.phone = Validator.phone(phone); }

    public void setDepartment(Department department) {
        if (department == null) {
            throw new InvalidInputException("Department cannot be empty.");
        }
        this.department = department;
    }

    // ---- Abstract behaviour each subclass must define ----
    public abstract String getType();

    /** Subclass-specific fields, pipe separated, used for file storage. */
    protected abstract String extraCsv();

    /** Subclass-specific lines for the detailed view. */
    protected abstract String extraDetails();

    // ---- Shared behaviour ----
    public String toCsv() {
        return String.join("|", getType(), id, name, email, phone,
                department.name(), joinDate.toString(), extraCsv());
    }

    public String toRow() {
        return String.format("%-8s %-22s %-11s %-12s %-11s %12.2f",
                id, name, getType(), department, joinDate, calculateSalary());
    }

    public static String rowHeader() {
        return String.format("%-8s %-22s %-11s %-12s %-11s %12s",
                "ID", "NAME", "TYPE", "DEPT", "JOINED", "NET PAY");
    }

    public String getDetails() {
        return "ID         : " + id + "\n"
             + "Name       : " + name + "\n"
             + "Type       : " + getType() + "\n"
             + "Email      : " + email + "\n"
             + "Phone      : " + phone + "\n"
             + "Department : " + department.getLabel() + "\n"
             + "Joined     : " + joinDate + "\n"
             + extraDetails()
             + salaryBreakdown();
    }

    @Override
    public int compareTo(Employee other) {
        return this.id.compareTo(other.id);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Employee e && e.id.equals(this.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return toRow();
    }
}
