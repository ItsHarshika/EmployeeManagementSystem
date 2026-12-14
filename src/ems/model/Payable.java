package ems.model;

/** Abstraction for anything that earns a monthly payout (interface + abstraction). */
public interface Payable {
    double calculateSalary();

    default String salaryBreakdown() {
        return String.format("Net monthly pay: Rs. %,.2f", calculateSalary());
    }
}
