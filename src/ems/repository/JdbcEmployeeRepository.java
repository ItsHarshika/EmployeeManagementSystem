package ems.repository;

import ems.model.Employee;
import ems.model.EmployeeFactory;
import java.sql.*;
import java.util.*;

/** SQLite storage. pay1..pay3 hold the type-specific pay fields (single-table inheritance). */
public class JdbcEmployeeRepository implements EmployeeRepository {
    private final Connection con;

    public JdbcEmployeeRepository(Connection con) throws SQLException {
        this.con = con;
        try (Statement s = con.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS employees (id TEXT PRIMARY KEY, type TEXT NOT NULL, "
                    + "name TEXT NOT NULL, email TEXT NOT NULL UNIQUE, phone TEXT NOT NULL, "
                    + "department TEXT NOT NULL, join_date TEXT NOT NULL, pay1 REAL, pay2 REAL, pay3 INTEGER)");
        }
    }

    @Override
    public void save(Employee e) {
        // toCsv(): type|id|name|email|phone|department|date|pay fields...
        String[] p = e.toCsv().split("\\|");
        String sql = "INSERT INTO employees(type,id,name,email,phone,department,join_date,pay1,pay2,pay3) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET name=excluded.name, "
                + "email=excluded.email, phone=excluded.phone, department=excluded.department, "
                + "join_date=excluded.join_date, pay1=excluded.pay1, pay2=excluded.pay2, pay3=excluded.pay3";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < 10; i++) ps.setString(i + 1, i < p.length ? p[i] : null);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Database error: " + ex.getMessage(), ex);
        }
    }

    private List<Employee> query(String where, String... args) {
        List<Employee> list = new ArrayList<>();
        String sql = "SELECT type,id,name,email,phone,department,join_date,pay1,pay2,pay3 FROM employees "
                + where + " ORDER BY id";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setString(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString(1);
                    StringJoiner line = new StringJoiner("|");
                    for (int i = 1; i <= 7; i++) line.add(rs.getString(i));
                    line.add(String.valueOf(rs.getDouble(8)));
                    if (type.equals("PART_TIME")) line.add(String.valueOf((int) rs.getDouble(9)));
                    if (type.equals("MANAGER")) {
                        line.add(String.valueOf(rs.getDouble(9)));
                        line.add(String.valueOf(rs.getInt(10)));
                    }
                    list.add(EmployeeFactory.fromCsv(line.toString()));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Database error: " + ex.getMessage(), ex);
        }
        return list;
    }

    @Override public List<Employee> findAll() { return query(""); }
    @Override public Optional<Employee> findById(String id) { return query("WHERE id=?", id).stream().findFirst(); }
    @Override public boolean existsById(String id) { return findById(id).isPresent(); }

    @Override
    public boolean deleteById(String id) {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM employees WHERE id=?")) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Database error: " + ex.getMessage(), ex);
        }
    }
}
