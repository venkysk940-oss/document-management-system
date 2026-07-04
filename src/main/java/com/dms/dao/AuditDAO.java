package com.dms.dao;

import com.dms.model.AuditLogEntry;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Data Access Object (DAO) interface for managing AuditLogEntry persistence.
 */
public interface AuditDAO {
    
    /**
     * Inserts an audit log entry.
     */
    void create(Connection conn, AuditLogEntry entry) throws SQLException;
    
    /**
     * Retrieves all audit log entries, ordered newest first.
     */
    List<AuditLogEntry> findAll(Connection conn) throws SQLException;
    
    /**
     * Retrieves all audit logs for a specific document.
     */
    List<AuditLogEntry> findByDocumentId(Connection conn, UUID documentId) throws SQLException;
}
