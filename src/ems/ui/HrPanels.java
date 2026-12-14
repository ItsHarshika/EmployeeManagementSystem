package ems.ui;

import ems.model.Employee;
import ems.service.AuthService;
import ems.service.HrService;
import java.io.PrintWriter;
import java.time.*;
import javax.swing.*;

/** Admin HR tabs and the employee self-service window. */
public class HrPanels {
    static void addAdminTabs(JTabbedPane tabs, HrService hr) {
        JTextField day = new JTextField(LocalDate.now().toString(), 10);
        TablePanel att = new TablePanel(() -> hr.rows("SELECT e.id,e.name,COALESCE(a.status,'NOT MARKED') "
                + "FROM employees e LEFT JOIN attendance a ON a.emp_id=e.id AND a.day=? "
                + "WHERE e.join_date<=? ORDER BY e.id", day.getText().trim(), day.getText().trim()),
                "ID", "Name", "Status");
        att.bar.add(new JLabel("Date:"));
        att.bar.add(day);
        for (String status : new String[]{"PRESENT", "ABSENT", "HALF_DAY"}) {
            att.button(status, () -> {
                for (Object[] r : att.selected()) hr.mark((String) r[0], LocalDate.parse(day.getText().trim()), status);
            });
        }

        TablePanel leave = new TablePanel(() -> hr.rows("SELECT l.id,l.emp_id,e.name,l.from_date,l.to_date,"
                + "l.reason,l.status FROM leaves l JOIN employees e ON e.id=l.emp_id ORDER BY l.id DESC"),
                "No.", "ID", "Name", "From", "To", "Reason", "Status");
        leave.button("Approve", () -> hr.decide(leave.selected().get(0)[0], true));
        leave.button("Reject", () -> hr.decide(leave.selected().get(0)[0], false));

        JTextField month = new JTextField(YearMonth.now().toString(), 7);
        TablePanel pay = new TablePanel(() -> hr.rows("SELECT emp_id,month,round(gross,2),round(deduction,2),"
                + "round(net,2) FROM payslips WHERE month=? ORDER BY emp_id", month.getText().trim()),
                "ID", "Month", "Salary", "Loss of pay", "Net");
        pay.bar.add(new JLabel("Month:"));
        pay.bar.add(month);
        pay.button("Generate", () -> hr.generate(YearMonth.parse(month.getText().trim())));
        pay.button("View Payslip", () -> show(pay, hr));

        tabs.addTab("Attendance", att);
        tabs.addTab("Leave", leave);
        tabs.addTab("Payslips", pay);
        refreshOnSelect(tabs);
    }

    private static void refreshOnSelect(JTabbedPane tabs) {
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() instanceof TablePanel p) p.refresh();
        });
    }

    private static void show(TablePanel panel, HrService hr) throws Exception {
        Object[] r = panel.selected().get(0);
        String text = hr.payslip((String) r[0], (String) r[1]);
        Object[] options = {"Save", "Close"};
        if (JOptionPane.showOptionDialog(panel, new JTextArea(text), "Payslip", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, options, options[1]) != 0) return;
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("payslip_" + r[0] + "_" + r[1] + ".txt"));
        if (fc.showSaveDialog(panel) == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter out = new PrintWriter(fc.getSelectedFile(), "UTF-8")) { out.print(text); }
        }
    }

    public static JFrame employeeFrame(Employee me, HrService hr, AuthService auth) {
        String id = me.getId();
        JTextArea profile = new JTextArea(me.getDetails() + "\n\nLeave days per year: " + HrService.YEARLY_LEAVE);
        profile.setEditable(false);

        TablePanel att = new TablePanel(() -> hr.rows(
                "SELECT day,status FROM attendance WHERE emp_id=? ORDER BY day DESC", id), "Date", "Status");
        TablePanel leave = new TablePanel(() -> hr.rows(
                "SELECT from_date,to_date,reason,status FROM leaves WHERE emp_id=? ORDER BY id DESC", id),
                "From", "To", "Reason", "Status");
        leave.button("Apply", () -> {
            JTextField from = new JTextField(LocalDate.now().toString()),
                    to = new JTextField(LocalDate.now().toString()), reason = new JTextField(25);
            Object[] form = {"From (YYYY-MM-DD)", from, "To", to, "Reason", reason,
                    "Days used this year: " + hr.leaveUsed(id, LocalDate.now().getYear())};
            if (JOptionPane.showConfirmDialog(leave, form, "Apply Leave",
                    JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                hr.apply(id, LocalDate.parse(from.getText().trim()), LocalDate.parse(to.getText().trim()),
                        reason.getText());
            }
        });
        TablePanel pay = new TablePanel(() -> hr.rows(
                "SELECT emp_id,month,round(net,2) FROM payslips WHERE emp_id=? ORDER BY month DESC", id),
                "ID", "Month", "Net pay");
        pay.button("View Payslip", () -> show(pay, hr));
        pay.button("Change Password", () -> {
            JPasswordField p = new JPasswordField();
            if (JOptionPane.showConfirmDialog(pay, new Object[]{"New password (min 6)", p}, "Password",
                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            if (p.getPassword().length < 6) throw new IllegalArgumentException("Password is too short.");
            auth.store(id, new String(p.getPassword()));
        });

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("My Profile", new JScrollPane(profile));
        tabs.addTab("My Attendance", att);
        tabs.addTab("My Leave", leave);
        tabs.addTab("My Payslips", pay);
        refreshOnSelect(tabs);
        JFrame frame = new JFrame("Employee Portal - " + me.getName());
        frame.add(tabs);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(750, 480);
        frame.setLocationRelativeTo(null);
        return frame;
    }
}
