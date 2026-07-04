package com.dms.dao.jdbc;

import com.dms.dao.AuditDAO;
import com.dms.model.AuditLogEntry;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JDBC implementation of the AuditDAO interface.
 * Implements prepared statements for queries to avoid SQL Injection.
 */
public class JDBCAuditDAO implements AuditDAO {

    @Override
    public void create(Connection conn, AuditLogEntry entry) throws SQLException {
        String sql = "INSERT INTO audit_log (action, document_id, user_id, details, timestamp) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, entry.getAction());
            
            if (entry.getDocumentId() != null) {
                stmt.setObject(2, entry.getDocumentId());
            } else {
                stmt.setNull(2, java.sql.Types.OTHER);
            }
            
            if (entry.getUserId() > 0) {
                stmt.setInt(3, entry.getUserId());
            } else {
                stmt.setNull(3, java.sql.Types.INTEGER);
            }
            
            stmt.setString(4, entry.getDetails());
            stmt.setTimestamp(5, Timestamp.valueOf(entry.getTimestamp()));
            stmt.executeUpdate();
            
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    entry.setId(rs.getInt(1));
                }
            }
        }
    }

    @Override
    public List<AuditLogEntry> findAll(Connection conn) throws SQLException {
        String sql = "SELECT id, action, document_id, user_id, details, timestamp FROM audit_log ORDER BY timestamp DESC";
        List<AuditLogEntry> logs = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                logs.add(mapAudit(rs));
            }
        }
        return logs;
    }

    @Override
    public List<AuditLogEntry> findByDocumentId(Connection conn, UUID documentId) throws SQLException {
        String sql = "SELECT id, action, document_id, user_id, details, timestamp FROM audit_log WHERE document_id = ? ORDER BY timestamp DESC";
        List<AuditLogEntry> logs = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, documentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapAudit(rs));
                }
            }
        }
        return logs;
    }

    private AuditLogEntry mapAudit(ResultSet rs) throws SQLException {
        UUID docId = null;
        Object obj = rs.getObject("document_id");
        if (obj instanceof UUID) {
            docId = (UUID) obj;
        } else if (obj != null) {
            try {
                docId = UUID.fromString(obj.toString());
            } catch (IllegalArgumentException e) {
                // Ignore mapping errors for non-standard UUID formats
            }
        }
        
        return new AuditLogEntry(
            rs.getInt("id"),
            rs.getString("action"),
            docId,
            rs.getInt("user_id"),
            rs.getString("details"),
            rs.getTimestamp("timestamp").toLocalDateTime()
        );
    }
}
