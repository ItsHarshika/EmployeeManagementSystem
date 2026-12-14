package ems.service;

import java.security.*;
import java.sql.*;
import java.util.Base64;

/** Admin login with salted, hashed passwords. */
public class AuthService {
    private final Connection con;

    public AuthService(Connection con) throws SQLException {
        this.con = con;
        try (Statement s = con.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS users (username TEXT PRIMARY KEY, salt TEXT, hash TEXT)");
            try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM users")) {
                if (rs.next() && rs.getInt(1) > 0) return;
            }
        }
        store("admin", "admin123");
    }

    /** First login of an employee: the initial password is the phone number. */
    public void ensure(String user, String initial) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM users WHERE username=?")) {
            ps.setString(1, user);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return;
            }
        }
        store(user, initial);
    }

    public boolean login(String user, String password) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT salt,hash FROM users WHERE username=?")) {
            ps.setString(1, user);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && hash(rs.getString(1), password).equals(rs.getString(2));
            }
        }
    }

    public void store(String user, String password) throws SQLException {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        String salt = Base64.getEncoder().encodeToString(bytes);
        try (PreparedStatement ps = con.prepareStatement("INSERT OR REPLACE INTO users VALUES(?,?,?)")) {
            ps.setString(1, user);
            ps.setString(2, salt);
            ps.setString(3, hash(salt, password));
            ps.executeUpdate();
        }
    }

    private static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(md.digest((salt + password).getBytes("UTF-8")));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
