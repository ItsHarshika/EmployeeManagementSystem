package ems.repository;

import ems.model.Employee;
import java.util.List;
import java.util.Optional;

/** Abstraction over storage so the service never cares whether data lives in a file or a DB. */
public interface EmployeeRepository {
    void save(Employee employee);
    Optional<Employee> findById(String id);
    List<Employee> findAll();
    boolean deleteById(String id);
    boolean existsById(String id);
}
