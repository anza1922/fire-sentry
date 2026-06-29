package com.firesentry.service;

import com.firesentry.config.DatabaseConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    public Path backupDatabase(Path backupDir) throws IOException, SQLException {
        Files.createDirectories(backupDir);
        Path file = backupDir.resolve("fire_sentry_backup_" + LocalDateTime.now().format(FORMAT) + ".sql");

        try (Connection conn = DatabaseConnection.getConnection();
             Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write("-- Fire Sentry Backup\n");
            w.write("-- Generated: " + LocalDateTime.now() + "\n\n");
            w.write("USE fire_sentry;\n\n");

            backupTable(conn, w, "roles", "id", "role_name");
            backupTable(conn, w, "users", "id", "username", "password", "full_name", "role_id", "status", "language");
            backupTable(conn, w, "fire_reports", "id", "location", "report_date", "reporter_id",
                    "fire_cause", "severity_level", "estimated_loss", "description",
                    "risk_score", "risk_level", "status", "latitude", "longitude", "photo_path",
                    "status_updated_at", "verified_at", "verified_by", "resolved_at", "resolved_by");
            backupTable(conn, w, "settings", "setting_key", "setting_value");
            backupTable(conn, w, "api_keys", "id", "api_key", "key_name", "is_active");
            try {
                backupTable(conn, w, "audit_logs", "id", "user_id", "username", "action",
                        "entity_type", "entity_id", "details", "created_at");
            } catch (SQLException ignored) {
                w.write("-- audit_logs belum tersedia\n");
            }
        }
        log.info("Backup database selesai: {}", file);
        return file;
    }

    private void backupTable(Connection conn, Writer w, String table, String... columns)
            throws SQLException, IOException {
        w.write("-- Table: " + table + "\n");
        String colList = String.join(", ", columns);
        String sql = "SELECT " + colList + " FROM " + table;
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            ResultSetMetaData meta = rs.getMetaData();
            while (rs.next()) {
                w.write("INSERT INTO " + table + " (" + colList + ") VALUES (");
                List<String> values = new ArrayList<>();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    values.add(sqlValue(rs, meta, i));
                }
                w.write(String.join(", ", values));
                w.write(");\n");
            }
        }
        w.write("\n");
    }

    private String sqlValue(ResultSet rs, ResultSetMetaData meta, int index) throws SQLException {
        Object value = rs.getObject(index);
        if (value == null) {
            return "NULL";
        }
        int type = meta.getColumnType(index);
        if (type == Types.INTEGER || type == Types.BIGINT || type == Types.DECIMAL
                || type == Types.DOUBLE || type == Types.FLOAT || type == Types.NUMERIC) {
            return value.toString();
        }
        if (type == Types.TIMESTAMP || type == Types.DATE || type == Types.TIME) {
            Timestamp ts = rs.getTimestamp(index);
            return ts == null ? "NULL" : "'" + ts + "'";
        }
        return "'" + value.toString().replace("'", "''") + "'";
    }
}
