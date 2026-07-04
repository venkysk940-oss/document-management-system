package com.dms.search;

import com.dms.dao.DocumentDAO;
import com.dms.model.Document;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Strategy implementation performing matches based on associated tags.
 */
public class SearchByTag implements SearchStrategy {

    private final DocumentDAO documentDAO;

    public SearchByTag(DocumentDAO documentDAO) {
        this.documentDAO = documentDAO;
    }

    @Override
    public List<Document> search(Connection conn, String query) throws SQLException {
        // Tag searches are normalized to lower-case values
        String cleanQuery = query.trim().toLowerCase();
        return documentDAO.findByTag(conn, cleanQuery);
    }
}
