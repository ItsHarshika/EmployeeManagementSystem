package ems.service;

import ems.exception.DuplicateEmployeeException;
import ems.exception.EmployeeNotFoundException;
import ems.model.*;
import ems.repository.EmployeeRepository;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** Business logic layer: CRUD, search, sorting and payroll reports. */
public class EmployeeService {
    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    // ---------- CRUD ----------

    public String nextId() {
        int max = repository.findAll().stream()
                .map(Employee::getId)
                .filter(id -> id.matches("EMP\\d+"))
                .mapToInt(id -> Integer.parseInt(id.substring(3)))
                .max().orElse(0);
        return String.format("EMP%03d", max + 1);
    }

    public void add(Employee employee) throws DuplicateEmployeeException {
        if (repository.existsById(employee.getId())) {
            throw new DuplicateEmployeeException("Employee ID already exists: " + employee.getId());
        }
        boolean emailTaken = repository.findAll().stream()
                .anyMatch(e -> e.getEmail().equalsIgnoreCase(employee.getEmail()));
        if (emailTaken) {
            throw new DuplicateEmployeeException("Email already registered: " + employee.getEmail());
        }
        repository.save(employee);
    }

    public Employee get(String id) throws EmployeeNotFoundException {
        return repository.findById(id.trim().toUpperCase())
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    /** Persists changes made to an employee object that was fetched via get(). */
    public void update(Employee employee) throws EmployeeNotFoundException, DuplicateEmployeeException {
        if (!repository.existsById(employee.getId())) {
            throw new EmployeeNotFoundException(employee.getId());
        }
        boolean emailTaken = repository.findAll().stream()
                .anyMatch(e -> !e.getId().equals(employee.getId())
                        && e.getEmail().equalsIgnoreCase(employee.getEmail()));
        if (emailTaken) {
            throw new DuplicateEmployeeException("Email already used by another employee: " + employee.getEmail());
        }
        repository.save(employee);
    }

    public Employee delete(String id) throws EmployeeNotFoundException {
        Employee e = get(id);
        repository.deleteById(e.getId());
        return e;
    }

    public List<Employee> getAll() {
        return repository.findAll();
    }

    // ---------- Search ----------

    public List<Employee> searchByName(String query) {
        String q = query.trim().toLowerCase();
        return repository.findAll().stream()
                .filter(e -> e.getName().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    public List<Employee> filterByDepartment(Department dept) {
        return repository.findAll().stream()
                .filter(e -> e.getDepartment() == dept)
                .collect(Collectors.toList());
    }

    public List<Employee> filterByType(String type) {
        return repository.findAll().stream()
                .filter(e -> e.getType().equalsIgnoreCase(type))
                .collect(Collectors.toList());
    }

    public List<Employee> filterBySalaryRange(double min, double max) {
        return repository.findAll().stream()
                .filter(e -> e.calculateSalary() >= min && e.calculateSalary() <= max)
                .collect(Collectors.toList());
    }

    // ---------- Sorting ----------

    public List<Employee> sorted(Comparator<Employee> comparator) {
        List<Employee> list = repository.findAll();
        list.sort(comparator);
        return list;
    }

    public static final Comparator<Employee> BY_NAME =
            Comparator.comparing(e -> e.getName().toLowerCase());
    public static final Comparator<Employee> BY_SALARY_DESC =
            Comparator.comparingDouble(Employee::calculateSalary).reversed();
    public static final Comparator<Employee> BY_JOIN_DATE =
            Comparator.comparing(Employee::getJoinDate);

    // ---------- Reports ----------

    public double totalPayroll() {
        return repository.findAll().stream().mapToDouble(Employee::calculateSalary).sum();
    }

    public double averageSalary() {
        return repository.findAll().stream().mapToDouble(Employee::calculateSalary).average().orElse(0);
    }

    public Optional<Employee> highestPaid() {
        return repository.findAll().stream().max(Comparator.comparingDouble(Employee::calculateSalary));
    }

    public Map<Department, Double> averageSalaryByDepartment() {
        return repository.findAll().stream().collect(Collectors.groupingBy(
                Employee::getDepartment, TreeMap::new,
                Collectors.averagingDouble(Employee::calculateSalary)));
    }

    public Map<String, Long> countByType() {
        return repository.findAll().stream().collect(Collectors.groupingBy(
                Employee::getType, TreeMap::new, Collectors.counting()));
    }

    // ---------- Demo data ----------

    public int loadSampleData() {
        if (!repository.findAll().isEmpty()) return 0;
        try {
            add(new Manager("EMP001", "Aarav Sharma", "aarav.sharma@company.com", "9876543210",
                    Department.ENGINEERING, LocalDate.of(2019, 6, 3), 90000, 15000, 8));
            add(new FullTimeEmployee("EMP002", "Priya Nair", "priya.nair@company.com", "9123456780",
                    Department.ENGINEERING, LocalDate.of(2021, 1, 18), 60000));
            add(new FullTimeEmployee("EMP003", "Rohan Mehta", "rohan.mehta@company.com", "9988776655",
                    Department.FINANCE, LocalDate.of(2020, 9, 7), 55000));
            add(new Manager("EMP004", "Sneha Iyer", "sneha.iyer@company.com", "9012345678",
                    Department.HR, LocalDate.of(2018, 3, 12), 75000, 10000, 4));
            add(new PartTimeEmployee("EMP005", "Karan Singh", "karan.singh@company.com", "8899001122",
                    Department.MARKETING, LocalDate.of(2023, 2, 1), 450, 80));
            add(new Intern("EMP006", "Ananya Das", "ananya.das@company.com", "7001234567",
                    Department.ENGINEERING, LocalDate.of(2024, 6, 1), 15000));
            add(new FullTimeEmployee("EMP007", "Vikram Rao", "vikram.rao@company.com", "9345678901",
                    Department.SALES, LocalDate.of(2022, 4, 25), 48000));
        } catch (DuplicateEmployeeException e) {
            throw new IllegalStateException(e);
        }
        return 7;
    }
}
