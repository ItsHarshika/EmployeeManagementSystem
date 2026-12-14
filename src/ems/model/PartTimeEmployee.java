package ems.model;

import ems.util.Validator;
import java.time.LocalDate;

/** Paid by the hour; no allowances or tax deduction. */
public class PartTimeEmployee extends Employee {
    private double hourlyRate;
    private int hoursWorked;

    public PartTimeEmployee(String id, String name, String email, String phone, Department department,
                            LocalDate joinDate, double hourlyRate, int hoursWorked) {
        super(id, name, email, phone, department, joinDate);
        setHourlyRate(hourlyRate);
        setHoursWorked(hoursWorked);
    }

    public double getHourlyRate() { return hourlyRate; }
    public int getHoursWorked() { return hoursWorked; }

    public void setHourlyRate(double hourlyRate) {
        this.hourlyRate = Validator.positive(hourlyRate, "Hourly rate");
    }

    public void setHoursWorked(int hoursWorked) {
        this.hoursWorked = Validator.nonNegative(hoursWorked, "Hours worked");
    }

    @Override
    public double calculateSalary() { return hourlyRate * hoursWorked; }

    @Override
    public String getType() { return "PART_TIME"; }

    @Override
    protected String extraCsv() { return hourlyRate + "|" + hoursWorked; }

    @Override
    protected String extraDetails() {
        return String.format("Hourly Rate: Rs. %,.2f%nHours/Month: %d%n", hourlyRate, hoursWorked);
    }
}
