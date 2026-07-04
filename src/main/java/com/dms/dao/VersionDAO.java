package com.dms.dao;

import com.dms.model.DocumentVersion;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Data Access Object (DAO) interface for managing DocumentVersion persistence.
 */
public interface VersionDAO {
    
    /**
     * Inserts a new document version metadata entry.
     */
    void create(Connection conn, DocumentVersion version) throws SQLException;
    
    /**
     * Retrieves all versions associated with a document, sorted by version number.
     */
    List<DocumentVersion> findByDocumentId(Connection conn, UUID documentId) throws SQLException;
    
    /**
     * Finds a specific version of a document.
     */
    Optional<DocumentVersion> findByDocumentIdAndVersionNumber(Connection conn, UUID documentId, int versionNumber) throws SQLException;
    
    /**
     * Calculates the next available version number for a document.
     */
    int getNextVersionNumber(Connection conn, UUID documentId) throws SQLException;
}
