package ems.model;

import ems.util.Validator;
import java.time.LocalDate;

/** Receives a fixed monthly stipend. */
public class Intern extends Employee {
    private double stipend;

    public Intern(String id, String name, String email, String phone,
                  Department department, LocalDate joinDate, double stipend) {
        super(id, name, email, phone, department, joinDate);
        setStipend(stipend);
    }

    public double getStipend() { return stipend; }

    public void setStipend(double stipend) {
        this.stipend = Validator.positive(stipend, "Stipend");
    }

    @Override
    public double calculateSalary() { return stipend; }

    @Override
    public String getType() { return "INTERN"; }

    @Override
    protected String extraCsv() { return String.valueOf(stipend); }

    @Override
    protected String extraDetails() {
        return String.format("Stipend    : Rs. %,.2f%n", stipend);
    }
}
