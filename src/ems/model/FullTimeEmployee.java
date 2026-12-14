package ems.model;

import ems.util.Validator;
import java.time.LocalDate;

/** Inheritance: a permanent employee paid a monthly base plus allowances, minus tax. */
public class FullTimeEmployee extends Employee {
    public static final double HRA_RATE = 0.20;
    public static final double DA_RATE = 0.10;
    public static final double TAX_RATE = 0.10;

    private double baseSalary;

    public FullTimeEmployee(String id, String name, String email, String phone,
                            Department department, LocalDate joinDate, double baseSalary) {
        super(id, name, email, phone, department, joinDate);
        setBaseSalary(baseSalary);
    }

    public double getBaseSalary() { return baseSalary; }

    public void setBaseSalary(double baseSalary) {
        this.baseSalary = Validator.positive(baseSalary, "Base salary");
    }

    public double getGrossSalary() {
        return baseSalary * (1 + HRA_RATE + DA_RATE);
    }

    @Override
    public double calculateSalary() {
        return getGrossSalary() * (1 - TAX_RATE);
    }

    @Override
    public String getType() { return "FULL_TIME"; }

    @Override
    protected String extraCsv() { return String.valueOf(baseSalary); }

    @Override
    protected String extraDetails() {
        return String.format("Base Salary: Rs. %,.2f (HRA %.0f%%, DA %.0f%%, Tax %.0f%%)%n",
                baseSalary, HRA_RATE * 100, DA_RATE * 100, TAX_RATE * 100);
    }
}
