package com.firesentry.service;

import com.firesentry.dao.AuditLogDAO;
import com.firesentry.model.AuditLog;
import com.firesentry.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;

public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public void log(User user, String action, String entityType, Integer entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setUserId(user != null ? user.getId() : null);
        entry.setUsername(user != null ? user.getUsername() : "SYSTEM");
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        try {
            auditLogDAO.log(entry);
        } catch (SQLException ex) {
            log.warn("Gagal menulis audit log: {}", ex.getMessage());
        }
    }

    public void logSystem(String action, String details) {
        log(null, action, "SYSTEM", null, details);
    }
}
