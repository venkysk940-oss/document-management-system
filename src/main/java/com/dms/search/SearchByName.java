package com.dms.search;

import com.dms.model.Document;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Strategy implementation performing substring matches on document names in the database.
 */
public class SearchByName implements SearchStrategy {

    @Override
    public List<Document> search(Connection conn, String query) throws SQLException {
        // Query to find documents matching names case-insensitively using PreparedStatement
        String sql = "SELECT id, name, created_by, created_at FROM documents WHERE LOWER(name) LIKE ? ORDER BY created_at DESC";
        List<Document> results = new ArrayList<>();
        
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "%" + query.toLowerCase() + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    UUID id = (UUID) rs.getObject("id");
                    results.add(new Document(
                        id,
                        rs.getString("name"),
                        rs.getInt("created_by"),
                        rs.getTimestamp("created_at").toLocalDateTime()
                    ));
                }
            }
        }
        return results;
    }
}
