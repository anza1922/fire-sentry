package com.firesentry.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Helper untuk tes DAO — membuat schema H2 in-memory yang mencerminkan
 * schema MySQL produksi, tapi berjalan tanpa server database eksternal.
 *
 * Setiap test class memanggil {@link #getConnection()} untuk mendapat
 * koneksi ke database yang sama dalam satu JVM run.
 */
public class TestDatabaseSetup {

    /** URL H2 in-memory yang shared selama satu JVM session. */
    public static final String JDBC_URL =
            "jdbc:h2:mem:fire_sentry_test;DB_CLOSE_DELAY=-1;MODE=MySQL;NON_KEYWORDS=VALUE";

    static {
        try {
            Class.forName("org.h2.Driver");
            initSchema();
        } catch (Exception e) {
            throw new RuntimeException("Gagal init H2 test schema", e);
        }
    }

    private TestDatabaseSetup() {}

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(JDBC_URL, "sa", "");
    }

    private static void initSchema() throws SQLException {
        try (Connection conn = getConnection();
             Statement st = conn.createStatement()) {

            // ── Roles ──────────────────────────────────────────────────
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS roles (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    role_name VARCHAR(50) NOT NULL UNIQUE
                )""");
            st.executeUpdate("INSERT IGNORE INTO roles(role_name) VALUES('ADMIN')");
            st.executeUpdate("INSERT IGNORE INTO roles(role_name) VALUES('PETUGAS')");

            // ── Users ──────────────────────────────────────────────────
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS users (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(50) NOT NULL UNIQUE,
                    password VARCHAR(255) NOT NULL,
                    full_name VARCHAR(100) NOT NULL,
                    role_id INT NOT NULL,
                    status ENUM('AKTIF','NONAKTIF') DEFAULT 'AKTIF',
                    language VARCHAR(10) DEFAULT 'id',
                    last_login_at DATETIME NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (role_id) REFERENCES roles(id)
                )""");

            // Admin default
            st.executeUpdate("""
                MERGE INTO users (username, password, full_name, role_id, status)
                KEY(username)
                VALUES('admin',
                       '$2a$12$y.Rt4Yo6j4rH.xHVa2Rla.HEqyqfTk90fh.xANfO18inek.TM80Qa',
                       'Administrator',
                       (SELECT id FROM roles WHERE role_name='ADMIN'),
                       'AKTIF')""");

            // ── Fire Reports ───────────────────────────────────────────
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS fire_reports (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    location VARCHAR(255) NOT NULL,
                    report_date DATETIME NOT NULL,
                    reporter_id INT NOT NULL,
                    fire_cause VARCHAR(255),
                    severity_level VARCHAR(20) NOT NULL,
                    estimated_loss DECIMAL(15,2) DEFAULT 0,
                    description TEXT,
                    risk_score INT DEFAULT 0,
                    risk_level VARCHAR(20),
                    status VARCHAR(30) DEFAULT 'BARU',
                    latitude DECIMAL(10,7) NULL,
                    longitude DECIMAL(10,7) NULL,
                    photo_path VARCHAR(500) NULL,
                    status_updated_at DATETIME NULL,
                    verified_at DATETIME NULL,
                    verified_by INT NULL,
                    resolved_at DATETIME NULL,
                    resolved_by INT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (reporter_id) REFERENCES users(id)
                )""");

            // ── Audit Logs ─────────────────────────────────────────────
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS audit_logs (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    user_id INT NULL,
                    username VARCHAR(50) NOT NULL,
                    action VARCHAR(100) NOT NULL,
                    entity_type VARCHAR(50) NULL,
                    entity_id INT NULL,
                    details TEXT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
                )""");

            // ── Settings ───────────────────────────────────────────────
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS settings (
                    setting_key VARCHAR(100) PRIMARY KEY,
                    setting_value TEXT NOT NULL,
                    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
                )""");
        }
    }

    /** Hapus semua data laporan antar test. */
    public static void clearReports() throws SQLException {
        try (Connection conn = getConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM fire_reports");
        }
    }
}
