package ems.model;

import java.time.LocalDate;

/** Factory pattern: rebuilds the correct Employee subclass from a stored line. */
public final class EmployeeFactory {
    private EmployeeFactory() {}

    public static Employee fromCsv(String line) {
        String[] p = line.split("\\|", -1);
        String type = p[0];
        String id = p[1], name = p[2], email = p[3], phone = p[4];
        Department dept = Department.valueOf(p[5]);
        LocalDate joined = LocalDate.parse(p[6]);

        return switch (type) {
            case "FULL_TIME" -> new FullTimeEmployee(id, name, email, phone, dept, joined,
                    Double.parseDouble(p[7]));
            case "MANAGER" -> new Manager(id, name, email, phone, dept, joined,
                    Double.parseDouble(p[7]), Double.parseDouble(p[8]), Integer.parseInt(p[9]));
            case "PART_TIME" -> new PartTimeEmployee(id, name, email, phone, dept, joined,
                    Double.parseDouble(p[7]), Integer.parseInt(p[8]));
            case "INTERN" -> new Intern(id, name, email, phone, dept, joined,
                    Double.parseDouble(p[7]));
            default -> throw new IllegalArgumentException("Unknown employee type: " + type);
        };
    }
}
