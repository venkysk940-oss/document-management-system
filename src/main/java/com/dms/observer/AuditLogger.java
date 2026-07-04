package com.dms.observer;

import com.dms.config.DatabaseConnectionManager;
import com.dms.dao.AuditDAO;
import com.dms.model.AuditLogEntry;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Concrete implementation of AuditObserver.
 * Listens for system actions and writes them directly to the audit log table.
 */
public class AuditLogger implements AuditObserver {

    private final AuditDAO auditDAO;

    public AuditLogger(AuditDAO auditDAO) {
        this.auditDAO = auditDAO;
    }

    @Override
    public void onAuditEvent(AuditEvent event) {
        AuditLogEntry entry = new AuditLogEntry();
        entry.setAction(event.getAction());
        entry.setDocumentId(event.getDocumentId());
        entry.setUserId(event.getUserId());
        entry.setDetails(event.getDetails());
        entry.setTimestamp(event.getTimestamp());

        // Standard JDBC connection obtained via the ConnectionManager
        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            auditDAO.create(conn, entry);
        } catch (SQLException e) {
            System.err.println("[AuditLogger] Database insert failed for action " 
                + event.getAction() + ": " + e.getMessage());
        }
    }
}
