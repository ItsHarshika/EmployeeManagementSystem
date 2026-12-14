package ems.ui;

import ems.exception.EmployeeException;
import ems.exception.InvalidInputException;
import ems.model.*;
import ems.service.EmployeeService;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Function;

/** Console front-end. Contains no business rules; it only talks to EmployeeService. */
public class ConsoleUI {
    private final EmployeeService service;
    private final Scanner in = new Scanner(System.in);

    public ConsoleUI(EmployeeService service) {
        this.service = service;
    }

    public void run() {
        System.out.println("==========================================");
        System.out.println("   EMPLOYEE MANAGEMENT SYSTEM  (Java OOP)");
        System.out.println("==========================================");
        boolean running = true;
        while (running) {
            printMenu();
            switch (readInt("Choose an option: ", 0, 10)) {
                case 1 -> addEmployee();
                case 2 -> viewAll();
                case 3 -> viewDetails();
                case 4 -> updateEmployee();
                case 5 -> deleteEmployee();
                case 6 -> search();
                case 7 -> sortView();
                case 8 -> reports();
                case 9 -> loadSample();
                case 10 -> showOopMap();
                case 0 -> running = false;
            }
        }
        System.out.println("Goodbye! All changes are saved in data/employees.txt");
    }

    private void printMenu() {
        System.out.println("\n---------------- MAIN MENU ----------------");
        System.out.println(" 1. Add employee           6. Search / filter");
        System.out.println(" 2. View all employees     7. Sort employees");
        System.out.println(" 3. View employee details  8. Payroll reports");
        System.out.println(" 4. Update employee        9. Load sample data");
        System.out.println(" 5. Delete employee       10. OOP concepts map");
        System.out.println(" 0. Exit");
    }

    // ---------------- Add ----------------

    private void addEmployee() {
        System.out.println("\nEmployee type: 1) Full-time  2) Part-time  3) Intern  4) Manager");
        int type = readInt("Type: ", 1, 4);
        String id = service.nextId();
        System.out.println("Assigned ID: " + id);

        String name = ask("Name: ", ems.util.Validator::name);
        String email = ask("Email: ", ems.util.Validator::email);
        String phone = ask("Phone (10 digits): ", ems.util.Validator::phone);
        Department dept = readDepartment();
        LocalDate joined = ask("Join date (YYYY-MM-DD): ", s -> {
            try { return LocalDate.parse(s.trim()); }
            catch (DateTimeParseException e) { throw new InvalidInputException("Use format YYYY-MM-DD."); }
        });

        Employee emp = switch (type) {
            case 1 -> new FullTimeEmployee(id, name, email, phone, dept, joined,
                    readDouble("Monthly base salary: "));
            case 2 -> new PartTimeEmployee(id, name, email, phone, dept, joined,
                    readDouble("Hourly rate: "), readInt("Hours worked this month: ", 0, 744));
            case 3 -> new Intern(id, name, email, phone, dept, joined, readDouble("Monthly stipend: "));
            default -> new Manager(id, name, email, phone, dept, joined,
                    readDouble("Monthly base salary: "), readDouble("Bonus: "),
                    readInt("Team size: ", 0, 1000));
        };

        try {
            service.add(emp);
            System.out.println("Employee added successfully.\n" + emp.getDetails());
        } catch (EmployeeException e) {
            System.out.println("Could not add employee: " + e.getMessage());
        }
    }

    // ---------------- View ----------------

    private void viewAll() {
        printTable(service.getAll());
    }

    private void viewDetails() {
        try {
            Employee e = service.get(readLine("Employee ID: "));
            System.out.println("\n" + e.getDetails());
        } catch (EmployeeException e) {
            System.out.println(e.getMessage());
        }
    }

    private void printTable(List<Employee> list) {
        if (list.isEmpty()) {
            System.out.println("No employees to show.");
            return;
        }
        System.out.println("\n" + Employee.rowHeader());
        System.out.println("-".repeat(80));
        list.forEach(e -> System.out.println(e.toRow()));
        System.out.println("-".repeat(80));
        System.out.println(list.size() + " record(s).");
    }

    // ---------------- Update ----------------

    private void updateEmployee() {
        try {
            Employee e = service.get(readLine("Employee ID to update: "));
            System.out.println("\n" + e.getDetails());
            System.out.println("\nUpdate: 1) Name 2) Email 3) Phone 4) Department 5) Pay details");
            int choice = readInt("Choice: ", 1, 5);
            switch (choice) {
                case 1 -> e.setName(ask("New name: ", ems.util.Validator::name));
                case 2 -> e.setEmail(ask("New email: ", ems.util.Validator::email));
                case 3 -> e.setPhone(ask("New phone: ", ems.util.Validator::phone));
                case 4 -> e.setDepartment(readDepartment());
                default -> updatePay(e);
            }
            service.update(e);
            System.out.println("Employee updated.\n" + e.getDetails());
        } catch (EmployeeException ex) {
            System.out.println("Update failed: " + ex.getMessage());
        }
    }

    /** Which fields can change depends on the runtime type of the employee. */
    private void updatePay(Employee e) {
        if (e instanceof Manager m) {
            m.setBaseSalary(readDouble("New base salary: "));
            m.setBonus(readDouble("New bonus: "));
            m.setTeamSize(readInt("New team size: ", 0, 1000));
        } else if (e instanceof FullTimeEmployee f) {
            f.setBaseSalary(readDouble("New base salary: "));
        } else if (e instanceof PartTimeEmployee p) {
            p.setHourlyRate(readDouble("New hourly rate: "));
            p.setHoursWorked(readInt("New hours worked: ", 0, 744));
        } else if (e instanceof Intern i) {
            i.setStipend(readDouble("New stipend: "));
        }
    }

    // ---------------- Delete ----------------

    private void deleteEmployee() {
        try {
            Employee e = service.get(readLine("Employee ID to delete: "));
            System.out.println(e.toRow());
            if (readLine("Type YES to confirm deletion: ").equals("YES")) {
                service.delete(e.getId());
                System.out.println("Employee deleted.");
            } else {
                System.out.println("Deletion cancelled.");
            }
        } catch (EmployeeException ex) {
            System.out.println(ex.getMessage());
        }
    }

    // ---------------- Search / sort ----------------

    private void search() {
        System.out.println("\nSearch by: 1) Name  2) Department  3) Type  4) Salary range");
        switch (readInt("Choice: ", 1, 4)) {
            case 1 -> printTable(service.searchByName(readLine("Name contains: ")));
            case 2 -> printTable(service.filterByDepartment(readDepartment()));
            case 3 -> {
                System.out.println("1) FULL_TIME 2) PART_TIME 3) INTERN 4) MANAGER");
                String[] types = {"FULL_TIME", "PART_TIME", "INTERN", "MANAGER"};
                printTable(service.filterByType(types[readInt("Type: ", 1, 4) - 1]));
            }
            default -> printTable(service.filterBySalaryRange(
                    readDouble("Minimum net pay: "), readDouble("Maximum net pay: ")));
        }
    }

    private void sortView() {
        System.out.println("\nSort by: 1) Name  2) Salary (high to low)  3) Join date");
        Comparator<Employee> c = switch (readInt("Choice: ", 1, 3)) {
            case 1 -> EmployeeService.BY_NAME;
            case 2 -> EmployeeService.BY_SALARY_DESC;
            default -> EmployeeService.BY_JOIN_DATE;
        };
        printTable(service.sorted(c));
    }

    // ---------------- Reports ----------------

    private void reports() {
        if (service.getAll().isEmpty()) {
            System.out.println("No data yet.");
            return;
        }
        System.out.println("\n========== PAYROLL REPORT ==========");
        System.out.printf("Total monthly payroll : Rs. %,.2f%n", service.totalPayroll());
        System.out.printf("Average net pay       : Rs. %,.2f%n", service.averageSalary());
        service.highestPaid().ifPresent(e ->
                System.out.printf("Highest paid          : %s (Rs. %,.2f)%n", e.getName(), e.calculateSalary()));
        System.out.println("\nHeadcount by type:");
        service.countByType().forEach((t, n) -> System.out.printf("  %-10s %d%n", t, n));
        System.out.println("\nAverage net pay by department:");
        service.averageSalaryByDepartment().forEach((d, avg) ->
                System.out.printf("  %-12s Rs. %,.2f%n", d, avg));
    }

    private void loadSample() {
        int n = service.loadSampleData();
        System.out.println(n == 0 ? "Sample data is only loaded into an empty system."
                                  : n + " sample employees loaded.");
    }

    private void showOopMap() {
        System.out.println("""

            OOP CONCEPTS IN THIS PROJECT
            Encapsulation : private fields + validated setters in Employee and subclasses
            Inheritance   : Manager -> FullTimeEmployee -> Employee ; PartTime, Intern -> Employee
            Polymorphism  : calculateSalary() behaves differently per type; one List<Employee> holds all
            Abstraction   : abstract class Employee, interfaces Payable and EmployeeRepository
            Others        : custom exceptions, factory method, layered design, Java streams
            """);
    }

    // ---------------- Input helpers ----------------

    private String readLine(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "";
    }

    private <T> T ask(String prompt, Function<String, T> parser) {
        while (true) {
            try {
                return parser.apply(readLine(prompt));
            } catch (InvalidInputException e) {
                System.out.println("  Invalid: " + e.getMessage());
            }
        }
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                int v = Integer.parseInt(readLine(prompt));
                if (v >= min && v <= max) return v;
                System.out.println("  Enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a whole number.");
            }
        }
    }

    private double readDouble(String prompt) {
        while (true) {
            try {
                double v = Double.parseDouble(readLine(prompt));
                if (v >= 0) return v;
                System.out.println("  Value cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a valid number.");
            }
        }
    }

    private Department readDepartment() {
        Department[] all = Department.values();
        for (int i = 0; i < all.length; i++) {
            System.out.printf("  %d) %s%n", i + 1, all[i].getLabel());
        }
        return all[readInt("Department: ", 1, all.length) - 1];
    }
}
