package ems.ui;

import ems.model.*;
import ems.service.AuthService;
import ems.service.EmployeeService;
import ems.service.HrService;
import java.awt.*;
import java.io.PrintWriter;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.DefaultTableModel;

public class MainFrame extends JFrame {
    private final EmployeeService service;
    private final AuthService auth;
    private final HrService hr;
    private final JTextField search = new JTextField(18);
    private final JComboBox<Object> deptFilter = new JComboBox<>();
    private final JTextArea report = new JTextArea();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Name", "Type", "Department", "Joined", "Net Pay (Rs.)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Class<?> getColumnClass(int c) { return c == 5 ? Double.class : String.class; }
    };
    private final JTable table = new JTable(model);

    public MainFrame(EmployeeService service, AuthService auth, HrService hr) {
        super("Employee Management System");
        this.service = service;
        this.auth = auth;
        this.hr = hr;
        deptFilter.addItem("All departments");
        for (Department d : Department.values()) deptFilter.addItem(d);
        deptFilter.addActionListener(e -> refresh());
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Search name:"));
        top.add(search);
        top.add(deptFilter);
        JPanel buttons = new JPanel();
        button(buttons, "Add", () -> edit(null));
        button(buttons, "Edit", () -> { Employee e = selected(); if (e != null) edit(e); });
        button(buttons, "View", this::view);
        button(buttons, "Delete", this::delete);
        button(buttons, "Load Sample Data", () -> { service.loadSampleData(); refresh(); });
        button(buttons, "Export CSV", this::export);
        button(buttons, "Change Password", this::changePassword);

        JPanel staff = new JPanel(new BorderLayout());
        staff.add(top, BorderLayout.NORTH);
        staff.add(new JScrollPane(table));
        staff.add(buttons, BorderLayout.SOUTH);
        report.setEditable(false);
        report.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Employees", staff);
        tabs.addTab("Payroll Report", new JScrollPane(report));
        HrPanels.addAdminTabs(tabs, hr);
        add(tabs);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(950, 560);
        setLocationRelativeTo(null);
        refresh();
    }

    private void button(JPanel p, String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> {
            try { action.run(); } catch (RuntimeException ex) { error(ex.getMessage()); }
        });
        p.add(b);
    }

    private void refresh() {
        String q = search.getText().trim().toLowerCase();
        model.setRowCount(0);
        for (Employee e : service.getAll()) {
            boolean deptOk = deptFilter.getSelectedIndex() <= 0 || deptFilter.getSelectedItem() == e.getDepartment();
            if (deptOk && e.getName().toLowerCase().contains(q)) {
                model.addRow(new Object[]{e.getId(), e.getName(), e.getType(), e.getDepartment().getLabel(),
                        e.getJoinDate().toString(), Math.round(e.calculateSalary() * 100) / 100.0});
            }
        }
        StringBuilder r = new StringBuilder(String.format(
                "Employees      : %d%nTotal payroll  : Rs. %,.2f%nAverage net pay: Rs. %,.2f%n",
                service.getAll().size(), service.totalPayroll(), service.averageSalary()));
        service.highestPaid().ifPresent(e -> r.append("Highest paid   : ").append(e.getName()).append('\n'));
        r.append("\nHeadcount by type\n");
        service.countByType().forEach((t, n) -> r.append(String.format("  %-12s %d%n", t, n)));
        r.append("\nAverage net pay by department\n");
        service.averageSalaryByDepartment().forEach((d, a) -> r.append(String.format("  %-12s Rs. %,.2f%n", d, a)));
        report.setText(r.toString());
    }

    private Employee selected() {
        int row = table.getSelectedRow();
        if (row < 0) { error("Select an employee first."); return null; }
        try {
            return service.get((String) model.getValueAt(table.convertRowIndexToModel(row), 0));
        } catch (Exception e) { error(e.getMessage()); return null; }
    }

    private void view() {
        Employee e = selected();
        if (e != null) JOptionPane.showMessageDialog(this, new JTextArea(e.getDetails()));
    }

    private void delete() {
        Employee e = selected();
        if (e == null || JOptionPane.showConfirmDialog(this, "Delete " + e.getName() + "?", "Confirm",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { service.delete(e.getId()); hr.purge(e.getId()); refresh(); } catch (Exception ex) { error(ex.getMessage()); }
    }

    /** Add (old == null) or edit. The form stays open until the input is valid or cancelled. */
    private void edit(Employee old) {
        JComboBox<String> type = new JComboBox<>(new String[]{"FULL_TIME", "PART_TIME", "INTERN", "MANAGER"});
        JComboBox<Department> dept = new JComboBox<>(Department.values());
        JTextField name = new JTextField(20), email = new JTextField(), phone = new JTextField(),
                joined = new JTextField(LocalDate.now().toString()),
                pay = new JTextField(), extra = new JTextField("0"), team = new JTextField("0");
        if (old != null) {
            type.setSelectedItem(old.getType());
            type.setEnabled(false);
            dept.setSelectedItem(old.getDepartment());
            name.setText(old.getName());
            email.setText(old.getEmail());
            phone.setText(old.getPhone());
            joined.setText(old.getJoinDate().toString());
            if (old instanceof FullTimeEmployee f) pay.setText(String.valueOf(f.getBaseSalary()));
            if (old instanceof Manager m) {
                extra.setText(String.valueOf(m.getBonus()));
                team.setText(String.valueOf(m.getTeamSize()));
            }
            if (old instanceof PartTimeEmployee p) {
                pay.setText(String.valueOf(p.getHourlyRate()));
                extra.setText(String.valueOf(p.getHoursWorked()));
            }
            if (old instanceof Intern i) pay.setText(String.valueOf(i.getStipend()));
        }
        Object[] form = {"Type", type, "Name", name, "Email", email, "Phone", phone, "Department", dept,
                "Join date (YYYY-MM-DD)", joined, "Base salary / Hourly rate / Stipend", pay,
                "Bonus (manager) / Hours (part-time)", extra, "Team size (manager)", team};
        while (JOptionPane.showConfirmDialog(this, form, old == null ? "Add Employee" : "Edit " + old.getId(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                String id = old == null ? service.nextId() : old.getId();
                String n = name.getText(), m = email.getText(), ph = phone.getText();
                Department d = (Department) dept.getSelectedItem();
                LocalDate j = LocalDate.parse(joined.getText().trim());
                double amount = Double.parseDouble(pay.getText().trim());
                Employee e = switch ((String) type.getSelectedItem()) {
                    case "FULL_TIME" -> new FullTimeEmployee(id, n, m, ph, d, j, amount);
                    case "PART_TIME" -> new PartTimeEmployee(id, n, m, ph, d, j, amount,
                            Integer.parseInt(extra.getText().trim()));
                    case "INTERN" -> new Intern(id, n, m, ph, d, j, amount);
                    default -> new Manager(id, n, m, ph, d, j, amount,
                            Double.parseDouble(extra.getText().trim()), Integer.parseInt(team.getText().trim()));
                };
                if (old == null) service.add(e); else service.update(e);
                refresh();
                return;
            } catch (Exception ex) {
                error("Check the input: " + ex.getMessage());
            }
        }
    }

    private void export() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("employees.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter out = new PrintWriter(fc.getSelectedFile(), "UTF-8")) {
            out.println("ID,Name,Type,Department,Joined,NetPay");
            for (Employee e : service.getAll()) {
                out.println(String.join(",", e.getId(), e.getName(), e.getType(), e.getDepartment().name(),
                        e.getJoinDate().toString(), String.valueOf(e.calculateSalary())));
            }
        } catch (Exception ex) { error(ex.getMessage()); }
    }

    private void changePassword() {
        JPasswordField field = new JPasswordField();
        if (JOptionPane.showConfirmDialog(this, new Object[]{"New password (min 6 characters)", field},
                "Change Password", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        if (field.getPassword().length < 6) { error("Password is too short."); return; }
        try {
            auth.store("admin", new String(field.getPassword()));
            JOptionPane.showMessageDialog(this, "Password changed.");
        } catch (Exception ex) { error(ex.getMessage()); }
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
