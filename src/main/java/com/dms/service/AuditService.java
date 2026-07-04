package com.dms.service;

import com.dms.config.DatabaseConnectionManager;
import com.dms.dao.AuditDAO;
import com.dms.exception.UnauthorizedActionException;
import com.dms.model.AuditLogEntry;
import com.dms.model.Role;
import com.dms.model.User;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Service managing access to system audit logs.
 * Enforces ADMIN-only access control.
 */
public class AuditService {

    private final AuditDAO auditDAO;

    public AuditService(AuditDAO auditDAO) {
        this.auditDAO = auditDAO;
    }

    /**
     * Retrieves all system audit logs.
     * Enforces RBAC: Only ADMIN role can access audit logs.
     */
    public List<AuditLogEntry> getAuditLogs(User actingUser) {
        if (actingUser == null || actingUser.getRole() != Role.ADMIN) {
            throw new UnauthorizedActionException("Access Denied: Only ADMIN users can view system audit logs.");
        }

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            return auditDAO.findAll(conn);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch system audit logs from the database", e);
        }
    }
}
