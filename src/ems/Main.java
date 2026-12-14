package ems;

import ems.repository.JdbcEmployeeRepository;
import ems.service.AuthService;
import ems.exception.EmployeeNotFoundException;
import ems.service.EmployeeService;
import ems.service.HrService;
import ems.ui.HrPanels;
import ems.ui.MainFrame;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                new File("data").mkdirs();
                Connection con = DriverManager.getConnection("jdbc:sqlite:data/ems.db");
                AuthService auth = new AuthService(con);
                EmployeeService service = new EmployeeService(new JdbcEmployeeRepository(con));
                HrService hr = new HrService(con, service);
                JTextField user = new JTextField();
                JPasswordField pass = new JPasswordField();
                while (true) {
                    int choice = JOptionPane.showConfirmDialog(null,
                            new Object[]{"Username", user, "Password", pass}, "EMS Login",
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (choice != JOptionPane.OK_OPTION) System.exit(0);
                    String name = user.getText().trim();
                    if (!name.equals("admin")) {
                        name = name.toUpperCase();
                        try {
                            auth.ensure(name, service.get(name).getPhone());
                        } catch (EmployeeNotFoundException ignored) { }
                    }
                    if (auth.login(name, new String(pass.getPassword()))) {
                        JFrame frame = name.equals("admin") ? new MainFrame(service, auth, hr)
                                : HrPanels.employeeFrame(service.get(name), hr, auth);
                        frame.setVisible(true);
                        break;
                    }
                    JOptionPane.showMessageDialog(null, "Wrong username or password.");
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Could not start: " + e.getMessage());
                System.exit(1);
            }
        });
    }
}
