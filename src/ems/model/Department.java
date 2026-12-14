package ems.model;

public enum Department {
    HR("Human Resources"),
    ENGINEERING("Engineering"),
    FINANCE("Finance"),
    MARKETING("Marketing"),
    SALES("Sales"),
    OPERATIONS("Operations");

    private final String label;

    Department(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
