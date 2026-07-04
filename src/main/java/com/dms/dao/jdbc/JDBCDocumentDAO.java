package com.dms.dao.jdbc;

import com.dms.dao.DocumentDAO;
import com.dms.model.Document;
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
 * JDBC implementation of the DocumentDAO interface.
 * Implements prepared statements for queries to avoid SQL Injection.
 */
public class JDBCDocumentDAO implements DocumentDAO {

    @Override
    public void create(Connection conn, Document document) throws SQLException {
        String sql = "INSERT INTO documents (id, name, created_by, created_at) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, document.getId());
            stmt.setString(2, document.getName());
            stmt.setInt(3, document.getCreatedBy());
            stmt.setTimestamp(4, Timestamp.valueOf(document.getCreatedAt()));
            stmt.executeUpdate();
        }
    }

    @Override
    public Optional<Document> findById(Connection conn, UUID id) throws SQLException {
        String sql = "SELECT id, name, created_by, created_at FROM documents WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapDocument(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Document> findAll(Connection conn) throws SQLException {
        String sql = "SELECT id, name, created_by, created_at FROM documents ORDER BY created_at DESC";
        List<Document> docs = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                docs.add(mapDocument(rs));
            }
        }
        return docs;
    }

    @Override
    public void delete(Connection conn, UUID id) throws SQLException {
        String sql = "DELETE FROM documents WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, id);
            stmt.executeUpdate();
        }
    }

    @Override
    public void addTag(Connection conn, UUID documentId, String tag) throws SQLException {
        // 1. Find or insert tag
        int tagId = -1;
        String findTagSql = "SELECT id FROM tags WHERE name = ?";
        try (PreparedStatement stmt = conn.prepareStatement(findTagSql)) {
            stmt.setString(1, tag);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    tagId = rs.getInt(1);
                }
            }
        }

        if (tagId == -1) {
            String insertTagSql = "INSERT INTO tags (name) VALUES (?)";
            try (PreparedStatement stmt = conn.prepareStatement(insertTagSql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                stmt.setString(1, tag);
                stmt.executeUpdate();
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        tagId = rs.getInt(1);
                    }
                }
            }
        }

        // 2. Associate tag with document
        String insertMappingSql = "INSERT INTO document_tags (document_id, tag_id) VALUES (?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(insertMappingSql)) {
            stmt.setObject(1, documentId);
            stmt.setInt(2, tagId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            // If the association already exists (unique violation), ignore it.
            // SQLState "23505" represents a unique constraint violation.
            if (!"23505".equals(e.getSQLState())) {
                throw e;
            }
        }
    }

    @Override
    public void removeTag(Connection conn, UUID documentId, String tag) throws SQLException {
        String sql = "DELETE FROM document_tags WHERE document_id = ? AND tag_id = (" +
                     "SELECT id FROM tags WHERE name = ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, documentId);
            stmt.setString(2, tag);
            stmt.executeUpdate();
        }
    }

    @Override
    public List<String> getTags(Connection conn, UUID documentId) throws SQLException {
        String sql = "SELECT t.name FROM tags t " +
                     "JOIN document_tags dt ON t.id = dt.tag_id " +
                     "WHERE dt.document_id = ? " +
                     "ORDER BY t.name ASC";
        List<String> tags = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, documentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tags.add(rs.getString("name"));
                }
            }
        }
        return tags;
    }

    @Override
    public List<Document> findByTag(Connection conn, String tag) throws SQLException {
        String sql = "SELECT d.id, d.name, d.created_by, d.created_at FROM documents d " +
                     "JOIN document_tags dt ON d.id = dt.document_id " +
                     "JOIN tags t ON dt.tag_id = t.id " +
                     "WHERE t.name = ? ORDER BY d.created_at DESC";
        List<Document> docs = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, tag);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    docs.add(mapDocument(rs));
                }
            }
        }
        return docs;
    }

    private Document mapDocument(ResultSet rs) throws SQLException {
        UUID docId = (UUID) rs.getObject("id");
        return new Document(
            docId,
            rs.getString("name"),
            rs.getInt("created_by"),
            rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
