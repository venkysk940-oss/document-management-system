package com.dms.search;

import com.dms.model.Document;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Interface defining the Strategy Pattern for document search operations.
 * Allows switching algorithms dynamically at runtime.
 */
public interface SearchStrategy {
    
    /**
     * Executes the search query using the defined strategy.
     * 
     * @param conn Database connection to perform operations within a transaction or session context.
     * @param query Search query text
     * @return List of matching Document metadata wrappers
     */
    List<Document> search(Connection conn, String query) throws SQLException;
}
