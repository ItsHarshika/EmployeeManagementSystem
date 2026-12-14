package ems.repository;

import ems.model.Employee;
import ems.model.EmployeeFactory;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Keeps employees in a HashMap for O(1) lookup and persists every change to a text file. */
public class FileEmployeeRepository implements EmployeeRepository {
    private final Path file;
    private final Map<String, Employee> store = new LinkedHashMap<>();

    public FileEmployeeRepository(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            if (!Files.exists(file)) return;
            int lineNo = 0;
            for (String line : Files.readAllLines(file)) {
                lineNo++;
                if (line.isBlank()) continue;
                try {
                    Employee e = EmployeeFactory.fromCsv(line);
                    store.put(e.getId(), e);
                } catch (RuntimeException ex) {
                    System.err.println("Skipping corrupt record on line " + lineNo + ": " + ex.getMessage());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }

    private void flush() {
        List<String> lines = new ArrayList<>();
        store.values().forEach(e -> lines.add(e.toCsv()));
        try {
            Files.write(file, lines);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }

    @Override
    public void save(Employee employee) {
        store.put(employee.getId(), employee);
        flush();
    }

    @Override
    public Optional<Employee> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Employee> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public boolean deleteById(String id) {
        boolean removed = store.remove(id) != null;
        if (removed) flush();
        return removed;
    }

    @Override
    public boolean existsById(String id) {
        return store.containsKey(id);
    }
}
