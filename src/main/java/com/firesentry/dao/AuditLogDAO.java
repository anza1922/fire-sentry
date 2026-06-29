package com.firesentry.dao;

import com.firesentry.config.DatabaseConnection;
import com.firesentry.model.AuditLog;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuditLogDAO {

    public void log(AuditLog entry) throws SQLException {
        String sql = "INSERT INTO audit_logs (user_id, username, action, entity_type, entity_id, details) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (entry.getUserId() != null) {
                ps.setInt(1, entry.getUserId());
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, entry.getUsername());
            ps.setString(3, entry.getAction());
            ps.setString(4, entry.getEntityType());
            if (entry.getEntityId() != null) {
                ps.setInt(5, entry.getEntityId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setString(6, entry.getDetails());
            ps.executeUpdate();
        }
    }

    public List<AuditLog> getRecentLogs(int limit) throws SQLException {
        List<AuditLog> logs = new ArrayList<>();
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }
        }
        return logs;
    }

    private AuditLog mapRow(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setId(rs.getInt("id"));
        int userId = rs.getInt("user_id");
        log.setUserId(rs.wasNull() ? null : userId);
        log.setUsername(rs.getString("username"));
        log.setAction(rs.getString("action"));
        log.setEntityType(rs.getString("entity_type"));
        int entityId = rs.getInt("entity_id");
        log.setEntityId(rs.wasNull() ? null : entityId);
        log.setDetails(rs.getString("details"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            log.setCreatedAt(ts.toLocalDateTime());
        }
        return log;
    }
}
