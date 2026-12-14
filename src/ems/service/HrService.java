package ems.service;

import ems.model.Employee;
import java.sql.*;
import java.time.*;
import java.util.*;

/** Attendance, leave and payroll rules. */
public class HrService {
    public static final int YEARLY_LEAVE = 18, WORKING_DAYS = 26;
    private final Connection con;
    private final EmployeeService employees;

    public HrService(Connection con, EmployeeService employees) {
        this.con = con;
        this.employees = employees;
        update("CREATE TABLE IF NOT EXISTS attendance (emp_id TEXT, day TEXT, status TEXT, PRIMARY KEY(emp_id,day))");
        update("CREATE TABLE IF NOT EXISTS leaves (id INTEGER PRIMARY KEY, emp_id TEXT, from_date TEXT, "
                + "to_date TEXT, reason TEXT, status TEXT)");
        update("CREATE TABLE IF NOT EXISTS payslips (emp_id TEXT, month TEXT, gross REAL, deduction REAL, "
                + "net REAL, PRIMARY KEY(emp_id,month))");
    }

    public List<Object[]> rows(String sql, Object... args) {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                List<Object[]> list = new ArrayList<>();
                int n = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    Object[] row = new Object[n];
                    for (int i = 0; i < n; i++) row[i] = rs.getObject(i + 1);
                    list.add(row);
                }
                return list;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private void update(String sql, Object... args) {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }

    private Employee find(String id) {
        return employees.getAll().stream().filter(e -> e.getId().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Employee not found: " + id));
    }

    public void mark(String id, LocalDate day, String status) {
        require(!day.isAfter(LocalDate.now()), "Cannot mark a future date.");
        require(!day.isBefore(find(id).getJoinDate()), "Date is before the joining date.");
        update("INSERT OR REPLACE INTO attendance VALUES(?,?,?)", id, day.toString(), status);
    }

    private static List<LocalDate> workingDays(LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1)).filter(d -> d.getDayOfWeek() != DayOfWeek.SUNDAY).toList();
    }

    public int leaveUsed(String id, int year) {
        int used = 0;
        for (Object[] r : rows("SELECT from_date,to_date FROM leaves WHERE emp_id=? AND status<>'REJECTED' "
                + "AND substr(from_date,1,4)=?", id, String.valueOf(year))) {
            used += workingDays(LocalDate.parse((String) r[0]), LocalDate.parse((String) r[1])).size();
        }
        return used;
    }

    public void apply(String id, LocalDate from, LocalDate to, String reason) {
        require(!to.isBefore(from), "End date is before start date.");
        require(from.getYear() == to.getYear(), "Apply separately for each year.");
        require(!from.isBefore(find(id).getJoinDate()), "Date is before the joining date.");
        require(!reason.isBlank(), "Enter a reason.");
        require(rows("SELECT id FROM leaves WHERE emp_id=? AND status<>'REJECTED' AND from_date<=? AND to_date>=?",
                id, to.toString(), from.toString()).isEmpty(), "Overlaps an existing request.");
        int days = workingDays(from, to).size();
        require(days > 0, "No working days selected.");
        require(leaveUsed(id, from.getYear()) + days <= YEARLY_LEAVE, "Not enough leave balance.");
        update("INSERT INTO leaves(emp_id,from_date,to_date,reason,status) VALUES(?,?,?,?,'PENDING')",
                id, from.toString(), to.toString(), reason.trim());
    }

    public void decide(Object leaveId, boolean approve) {
        List<Object[]> found = rows("SELECT emp_id,from_date,to_date FROM leaves WHERE id=? AND status='PENDING'",
                leaveId);
        require(!found.isEmpty(), "Only pending requests can be changed.");
        Object[] r = found.get(0);
        if (approve) {
            for (LocalDate d : workingDays(LocalDate.parse((String) r[1]), LocalDate.parse((String) r[2]))) {
                update("INSERT OR REPLACE INTO attendance VALUES(?,?,'LEAVE')", r[0], d.toString());
            }
        }
        update("UPDATE leaves SET status=? WHERE id=?", approve ? "APPROVED" : "REJECTED", leaveId);
    }

    /** Loss of pay = net / 26 for each absent day (half for a half day). Part-timers are paid by hours. */
    public void generate(YearMonth month) {
        require(!month.isAfter(YearMonth.now()), "Cannot generate a future month.");
        for (Employee e : employees.getAll()) {
            if (e.getJoinDate().isAfter(month.atEndOfMonth())) continue;
            double lost = 0;
            for (Object[] r : rows("SELECT status FROM attendance WHERE emp_id=? AND substr(day,1,7)=?",
                    e.getId(), month.toString())) {
                if (r[0].equals("ABSENT")) lost += 1;
                if (r[0].equals("HALF_DAY")) lost += 0.5;
            }
            double gross = e.calculateSalary();
            double cut = e.getType().equals("PART_TIME") ? 0 : Math.min(gross, gross / WORKING_DAYS * lost);
            update("INSERT OR REPLACE INTO payslips VALUES(?,?,?,?,?)",
                    e.getId(), month.toString(), gross, cut, gross - cut);
        }
    }

    public String payslip(String id, String month) {
        Object[] r = rows("SELECT gross,deduction,net FROM payslips WHERE emp_id=? AND month=?", id, month).get(0);
        Employee e = find(id);
        return String.format("PAYSLIP  %s%n%nEmployee   : %s (%s)%nDepartment : %s%nType       : %s%n%n"
                + "Salary     : Rs. %,.2f%nLoss of pay: Rs. %,.2f%nNET PAY    : Rs. %,.2f%n",
                month, e.getName(), id, e.getDepartment().getLabel(), e.getType(), r[0], r[1], r[2]);
    }

    /** Removes an employee's records, so a reused ID starts clean. */
    public void purge(String id) {
        for (String table : new String[]{"attendance", "leaves", "payslips"}) {
            update("DELETE FROM " + table + " WHERE emp_id=?", id);
        }
        update("DELETE FROM users WHERE username=?", id);
    }
}
