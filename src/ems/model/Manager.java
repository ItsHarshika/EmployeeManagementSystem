package ems.model;

import ems.util.Validator;
import java.time.LocalDate;

/** Multi-level inheritance: Manager -> FullTimeEmployee -> Employee. */
public class Manager extends FullTimeEmployee {
    private double bonus;
    private int teamSize;

    public Manager(String id, String name, String email, String phone, Department department,
                   LocalDate joinDate, double baseSalary, double bonus, int teamSize) {
        super(id, name, email, phone, department, joinDate, baseSalary);
        setBonus(bonus);
        setTeamSize(teamSize);
    }

    public double getBonus() { return bonus; }
    public int getTeamSize() { return teamSize; }

    public void setBonus(double bonus) { this.bonus = Validator.nonNegative(bonus, "Bonus"); }
    public void setTeamSize(int teamSize) { this.teamSize = Validator.nonNegative(teamSize, "Team size"); }

    /** Method overriding: reuses the parent's formula and adds the bonus. */
    @Override
    public double calculateSalary() {
        return super.calculateSalary() + bonus;
    }

    @Override
    public String getType() { return "MANAGER"; }

    @Override
    protected String extraCsv() { return super.extraCsv() + "|" + bonus + "|" + teamSize; }

    @Override
    protected String extraDetails() {
        return super.extraDetails()
             + String.format("Bonus      : Rs. %,.2f%nTeam Size  : %d%n", bonus, teamSize);
    }
}
