package com.dms.dao.jdbc;

import com.dms.dao.VersionDAO;
import com.dms.model.DocumentVersion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC implementation of the VersionDAO interface.
 * Implements prepared statements for queries to avoid SQL Injection.
 */
public class JDBCVersionDAO implements VersionDAO {

    @Override
    public void create(Connection conn, DocumentVersion version) throws SQLException {
        String sql = "INSERT INTO document_versions (id, document_id, version_number, file_path, checksum, uploaded_by, uploaded_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, version.getId());
            stmt.setObject(2, version.getDocumentId());
            stmt.setInt(3, version.getVersionNumber());
            stmt.setString(4, version.getFilePath());
            stmt.setString(5, version.getChecksum());
            stmt.setInt(6, version.getUploadedBy());
            stmt.setTimestamp(7, Timestamp.valueOf(version.getUploadedAt()));
            stmt.executeUpdate();
        }
    }

    @Override
    public List<DocumentVersion> findByDocumentId(Connection conn, UUID documentId) throws SQLException {
        String sql = "SELECT id, document_id, version_number, file_path, checksum, uploaded_by, uploaded_at FROM document_versions WHERE document_id = ? ORDER BY version_number ASC";
        List<DocumentVersion> versions = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, documentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    versions.add(mapVersion(rs));
                }
            }
        }
        return versions;
    }

    @Override
    public Optional<DocumentVersion> findByDocumentIdAndVersionNumber(Connection conn, UUID documentId, int versionNumber) throws SQLException {
        String sql = "SELECT id, document_id, version_number, file_path, checksum, uploaded_by, uploaded_at FROM document_versions WHERE document_id = ? AND version_number = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, documentId);
            stmt.setInt(2, versionNumber);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapVersion(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public int getNextVersionNumber(Connection conn, UUID documentId) throws SQLException {
        String sql = "SELECT MAX(version_number) FROM document_versions WHERE document_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, documentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    int max = rs.getInt(1);
                    return max + 1; // Handled as 0 default in JDBC for null, resulting in 1
                }
            }
        }
        return 1;
    }

    private DocumentVersion mapVersion(ResultSet rs) throws SQLException {
        return new DocumentVersion(
            (UUID) rs.getObject("id"),
            (UUID) rs.getObject("document_id"),
            rs.getInt("version_number"),
            rs.getString("file_path"),
            rs.getString("checksum"),
            rs.getInt("uploaded_by"),
            rs.getTimestamp("uploaded_at").toLocalDateTime()
        );
    }
}
