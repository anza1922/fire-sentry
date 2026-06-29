package com.firesentry.dao;

import com.firesentry.config.DatabaseConnection;
import com.firesentry.model.User;
import com.firesentry.util.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Akses data untuk tabel users & roles.
 * Mencakup autentikasi login dan operasi CRUD manajemen user.
 */
public class UserDAO {

    /**
     * Memeriksa kredensial login. Mengembalikan User jika berhasil,
     * atau null jika username tidak ada / password salah / akun nonaktif.
     */
    public User login(String username, String plainPassword) throws SQLException {
        String sql = "SELECT u.id, u.username, u.password, u.full_name, u.status, r.role_name " +
                "FROM users u JOIN roles r ON u.role_id = r.id " +
                "WHERE u.username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null; // username tidak ditemukan
                }
                String storedHash = rs.getString("password");
                if (!PasswordUtil.matches(plainPassword, storedHash)) {
                    return null; // password salah
                }
                if ("NONAKTIF".equalsIgnoreCase(rs.getString("status"))) {
                    return null; // akun dinonaktifkan
                }
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setFullName(rs.getString("full_name"));
                user.setRole(rs.getString("role_name"));
                user.setStatus(rs.getString("status"));
                return user;
            }
        }
    }

    public List<User> getAllUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT u.id, u.username, u.full_name, u.status, r.role_name " +
                "FROM users u JOIN roles r ON u.role_id = r.id ORDER BY u.id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setFullName(rs.getString("full_name"));
                user.setRole(rs.getString("role_name"));
                user.setStatus(rs.getString("status"));
                users.add(user);
            }
        }
        return users;
    }

    public boolean usernameExists(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void addUser(User user, String plainPassword) throws SQLException {
        String sql = "INSERT INTO users (username, password, full_name, role_id, status) " +
                "VALUES (?, ?, ?, (SELECT id FROM roles WHERE role_name = ?), ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, PasswordUtil.hash(plainPassword));
            ps.setString(3, user.getFullName());
            ps.setString(4, user.getRole());
            ps.setString(5, user.getStatus());
            ps.executeUpdate();
        }
    }

    /**
     * Update data user. Jika newPlainPassword null/kosong, password lama dipertahankan.
     */
    public void updateUser(User user, String newPlainPassword) throws SQLException {
        boolean changePassword = newPlainPassword != null && !newPlainPassword.isBlank();

        String sql = changePassword
                ? "UPDATE users SET full_name = ?, role_id = (SELECT id FROM roles WHERE role_name = ?), " +
                  "status = ?, password = ? WHERE id = ?"
                : "UPDATE users SET full_name = ?, role_id = (SELECT id FROM roles WHERE role_name = ?), " +
                  "status = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getRole());
            ps.setString(3, user.getStatus());
            if (changePassword) {
                ps.setString(4, PasswordUtil.hash(newPlainPassword));
                ps.setInt(5, user.getId());
            } else {
                ps.setInt(4, user.getId());
            }
            ps.executeUpdate();
        }
    }

    public void deleteUser(int id) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /**
     * Menghitung jumlah user dengan role ADMIN yang berstatus AKTIF.
     * Digunakan untuk mencegah penghapusan Admin terakhir.
     */
    public int countAdmins() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users u JOIN roles r ON u.role_id = r.id " +
                     "WHERE r.role_name = 'ADMIN' AND u.status = 'AKTIF'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
