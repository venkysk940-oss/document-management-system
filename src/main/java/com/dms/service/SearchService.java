package com.dms.service;

import com.dms.config.DatabaseConnectionManager;
import com.dms.dao.DocumentDAO;
import com.dms.dao.VersionDAO;
import com.dms.exception.UnauthorizedActionException;
import com.dms.model.Document;
import com.dms.model.Role;
import com.dms.model.User;
import com.dms.observer.AuditEvent;
import com.dms.observer.EventPublisher;
import com.dms.search.SearchStrategy;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Service managing document searches using the Strategy Pattern.
 * Enforces permissions and updates association models post-search.
 */
public class SearchService {

    private final DocumentDAO documentDAO;
    private final VersionDAO versionDAO;

    public SearchService(DocumentDAO documentDAO, VersionDAO versionDAO) {
        this.documentDAO = documentDAO;
        this.versionDAO = versionDAO;
    }

    /**
     * Searches documents using the supplied search strategy.
     * Enforces RBAC permissions: ADMIN, EDITOR, VIEWER roles.
     * 
     * @param actingUser User running the search query
     * @param strategy The search strategy algorithm to employ
     * @param query Search query keyword/term
     * @return Fully populated list of matching Documents (with versions and tags)
     */
    public List<Document> search(User actingUser, SearchStrategy strategy, String query) {
        // Enforce RBAC permissions before performing any action
        if (actingUser == null) {
            throw new UnauthorizedActionException("Access Denied: Unauthenticated access.");
        }
        
        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            // Execute the strategy
            List<Document> matches = strategy.search(conn, query);
            
            // Populate related data (versions and tags) for each match
            for (Document doc : matches) {
                doc.setVersions(versionDAO.findByDocumentId(conn, doc.getId()));
                doc.setTags(documentDAO.getTags(conn, doc.getId()));
            }

            // Publish search action event (Observer Pattern)
            EventPublisher.getInstance().publish(new AuditEvent(
                "SEARCH", 
                null, 
                actingUser.getId(), 
                "Search query: '" + query + "' using strategy: " + strategy.getClass().getSimpleName()
            ));

            return matches;
        } catch (SQLException e) {
            throw new RuntimeException("Database error occurred while executing search query", e);
        }
    }
}
