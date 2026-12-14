package ems.test;

import ems.exception.*;
import ems.model.*;
import ems.repository.FileEmployeeRepository;
import ems.service.EmployeeService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/** Dependency-free test runner: run with  java -cp out ems.test.EmsTests */
public class EmsTests {
    private static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        testPolymorphicSalary();
        testEncapsulationValidation();
        testCrudAndDuplicates();
        testSearchSortAndReports();
        testPersistence();
        System.out.printf("%nResult: %d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean condition) {
        if (condition) { passed++; System.out.println("PASS  " + name); }
        else { failed++; System.out.println("FAIL  " + name); }
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 0.01; }

    private static EmployeeService newService(Path file) {
        return new EmployeeService(new FileEmployeeRepository(file));
    }

    private static Path tempFile() throws Exception {
        Path p = Files.createTempFile("ems-test", ".txt");
        Files.delete(p);
        return p;
    }

    static void testPolymorphicSalary() {
        LocalDate d = LocalDate.of(2022, 1, 1);
        List<Employee> staff = List.of(
            new FullTimeEmployee("E1", "Test One", "one@x.com", "9000000001", Department.HR, d, 50000),
            new Manager("E2", "Test Two", "two@x.com", "9000000002", Department.HR, d, 50000, 5000, 3),
            new PartTimeEmployee("E3", "Test Three", "three@x.com", "9000000003", Department.HR, d, 200, 50),
            new Intern("E4", "Test Four", "four@x.com", "9000000004", Department.HR, d, 12000));
        check("FullTime net = 50000*1.3*0.9", near(staff.get(0).calculateSalary(), 58500));
        check("Manager net = FullTime net + bonus", near(staff.get(1).calculateSalary(), 63500));
        check("PartTime net = rate*hours", near(staff.get(2).calculateSalary(), 10000));
        check("Intern net = stipend", near(staff.get(3).calculateSalary(), 12000));
        check("Manager is a FullTimeEmployee and an Employee",
              staff.get(1) instanceof FullTimeEmployee && staff.get(1) instanceof Employee);
    }

    static void testEncapsulationValidation() {
        LocalDate d = LocalDate.of(2022, 1, 1);
        Employee e = new Intern("E1", "Valid Name", "v@x.com", "9000000001", Department.HR, d, 10000);
        check("Bad email rejected", throwsInvalid(() -> e.setEmail("not-an-email")));
        check("Bad phone rejected", throwsInvalid(() -> e.setPhone("12345")));
        check("Bad name rejected", throwsInvalid(() -> e.setName("X1")));
        check("Negative stipend rejected", throwsInvalid(() -> ((Intern) e).setStipend(-5)));
        check("Future join date rejected", throwsInvalid(() ->
              new Intern("E9", "Future Guy", "f@x.com", "9000000009", Department.HR,
                         LocalDate.now().plusDays(3), 1000)));
        check("Valid change accepted", noThrow(() -> e.setName("Another Name")) && e.getName().equals("Another Name"));
    }

    static void testCrudAndDuplicates() throws Exception {
        EmployeeService s = newService(tempFile());
        check("First generated ID is EMP001", s.nextId().equals("EMP001"));
        s.add(new Intern("EMP001", "Alpha Beta", "a@x.com", "9000000001", Department.HR,
                         LocalDate.of(2023, 1, 1), 10000));
        check("Next ID increments", s.nextId().equals("EMP002"));
        check("Duplicate ID blocked", throwsChecked(() ->
              s.add(new Intern("EMP001", "Other Person", "b@x.com", "9000000002", Department.HR,
                               LocalDate.of(2023, 1, 1), 10000))));
        check("Duplicate email blocked", throwsChecked(() ->
              s.add(new Intern("EMP002", "Other Person", "A@x.com", "9000000002", Department.HR,
                               LocalDate.of(2023, 1, 1), 10000))));
        Employee e = s.get("emp001");
        e.setName("Alpha Gamma");
        s.update(e);
        check("Update persisted in memory", s.get("EMP001").getName().equals("Alpha Gamma"));
        s.delete("EMP001");
        check("Deleted employee not found", throwsChecked(() -> s.get("EMP001")));
        check("Deleting missing ID throws", throwsChecked(() -> s.delete("EMP999")));
    }

    static void testSearchSortAndReports() throws Exception {
        EmployeeService s = newService(tempFile());
        s.loadSampleData();
        check("Sample data loads 7 records", s.getAll().size() == 7);
        check("Name search is case-insensitive", s.searchByName("PRIYA").size() == 1);
        check("Department filter works", s.filterByDepartment(Department.ENGINEERING).size() == 3);
        check("Type filter works", s.filterByType("MANAGER").size() == 2);
        check("Sort by salary puts highest first",
              s.sorted(EmployeeService.BY_SALARY_DESC).get(0).getId().equals("EMP001"));
        check("Highest paid is EMP001", s.highestPaid().get().getId().equals("EMP001"));
        check("Total payroll is positive", s.totalPayroll() > 0);
        check("countByType includes INTERN=1", s.countByType().get("INTERN") == 1L);
    }

    static void testPersistence() throws Exception {
        Path f = tempFile();
        EmployeeService s1 = newService(f);
        s1.loadSampleData();
        s1.delete("EMP003");
        EmployeeService s2 = newService(f); // simulates restarting the program
        check("Data survives restart", s2.getAll().size() == 6);
        check("Manager subtype restored", s2.get("EMP001") instanceof Manager);
        check("Deleted record stays deleted", throwsChecked(() -> s2.get("EMP003")));
        Files.deleteIfExists(f);
    }

    // ---- tiny helpers ----
    interface Action { void run() throws Exception; }

    private static boolean throwsInvalid(Action a) {
        try { a.run(); return false; } catch (InvalidInputException e) { return true; } catch (Exception e) { return false; }
    }
    private static boolean throwsChecked(Action a) {
        try { a.run(); return false; } catch (EmployeeException e) { return true; } catch (Exception e) { return false; }
    }
    private static boolean noThrow(Action a) {
        try { a.run(); return true; } catch (Exception e) { return false; }
    }
}
