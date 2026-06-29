package com.firesentry.service;

import com.firesentry.config.DatabaseConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;

public class DatabaseMigrator {

    private static final Logger log = LoggerFactory.getLogger(DatabaseMigrator.class);

    private DatabaseMigrator() {
    }

    public static void migrate() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            addColumnIfMissing(conn, "fire_reports", "latitude", "DECIMAL(10,7) NULL");
            addColumnIfMissing(conn, "fire_reports", "longitude", "DECIMAL(10,7) NULL");
            addColumnIfMissing(conn, "fire_reports", "photo_path", "VARCHAR(500) NULL");
            addColumnIfMissing(conn, "fire_reports", "status_updated_at", "DATETIME NULL");
            addColumnIfMissing(conn, "fire_reports", "verified_at", "DATETIME NULL");
            addColumnIfMissing(conn, "fire_reports", "verified_by", "INT NULL");
            addColumnIfMissing(conn, "fire_reports", "resolved_at", "DATETIME NULL");
            addColumnIfMissing(conn, "fire_reports", "resolved_by", "INT NULL");

            addColumnIfMissing(conn, "users", "last_login_at", "DATETIME NULL");
            addColumnIfMissing(conn, "users", "language", "VARCHAR(10) DEFAULT 'id'");

            createAuditTable(conn);
            createSettingsTable(conn);
            createApiKeysTable(conn);

            migrateAdminPassword(conn);

            log.info("Database migration selesai.");
        } catch (SQLException ex) {
            log.error("Migrasi database gagal: {}", ex.getMessage(), ex);
        }
    }

    private static void migrateAdminPassword(Connection conn) throws SQLException {
        String sql = "SELECT id, password FROM users WHERE username = 'admin'";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String storedHash = rs.getString("password");
                if (storedHash != null && storedHash.length() == 64) {
                    String bcryptHash = "$2a$12$y.Rt4Yo6j4rH.xHVa2Rla.HEqyqfTk90fh.xANfO18inek.TM80Qa";
                    try (PreparedStatement update = conn.prepareStatement(
                            "UPDATE users SET password = ? WHERE id = ?")) {
                        update.setString(1, bcryptHash);
                        update.setInt(2, rs.getInt("id"));
                        update.executeUpdate();
                        log.info("Password admin dimigrasi dari SHA-256 ke BCrypt");
                    }
                }
            }
        }
    }

    private static void addColumnIfMissing(Connection conn, String table, String column, String definition)
            throws SQLException {
        if (!columnExists(conn, table, column)) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
                log.info("Kolom {}.{} ditambahkan", table, column);
            }
        }
    }

    private static boolean columnExists(Connection conn, String table, String column) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), null, table, column)) {
            return rs.next();
        }
    }

    private static void createAuditTable(Connection conn) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS audit_logs (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "user_id INT NULL, " +
                "username VARCHAR(50) NOT NULL, " +
                "action VARCHAR(100) NOT NULL, " +
                "entity_type VARCHAR(50) NULL, " +
                "entity_id INT NULL, " +
                "details TEXT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL" +
                ")";
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    private static void createSettingsTable(Connection conn) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS settings (" +
                "setting_key VARCHAR(100) PRIMARY KEY, " +
                "setting_value TEXT NOT NULL, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ")";
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(sql);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT IGNORE INTO settings (setting_key, setting_value) VALUES (?, ?)")) {
            ps.setString(1, "language");
            ps.setString(2, "id");
            ps.executeUpdate();
            ps.setString(1, "dark_mode");
            ps.setString(2, "false");
            ps.executeUpdate();
            ps.setString(1, "api_key");
            ps.setString(2, "");
            ps.executeUpdate();
        }
    }

    private static void createApiKeysTable(Connection conn) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS api_keys (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "api_key VARCHAR(64) NOT NULL UNIQUE, " +
                "key_name VARCHAR(100) NOT NULL, " +
                "is_active BOOLEAN DEFAULT TRUE, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(sql);
        }
    }
}
