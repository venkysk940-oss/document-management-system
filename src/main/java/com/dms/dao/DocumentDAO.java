package com.dms.dao;

import com.dms.model.Document;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Data Access Object (DAO) interface for managing Document metadata and tag persistence.
 */
public interface DocumentDAO {
    
    /**
     * Inserts a new Document record.
     */
    void create(Connection conn, Document document) throws SQLException;
    
    /**
     * Finds a Document by its unique UUID, without populating versions.
     */
    Optional<Document> findById(Connection conn, UUID id) throws SQLException;
    
    /**
     * Retrieves all Documents in the system.
     */
    List<Document> findAll(Connection conn) throws SQLException;
    
    /**
     * Deletes a Document by its unique UUID (cascade deletes versions on database level).
     */
    void delete(Connection conn, UUID id) throws SQLException;
    
    /**
     * Associates a tag string with a document in the database.
     */
    void addTag(Connection conn, UUID documentId, String tag) throws SQLException;
    
    /**
     * Removes an associated tag string from a document.
     */
    void removeTag(Connection conn, UUID documentId, String tag) throws SQLException;
    
    /**
     * Retrieves all tag strings associated with a specific document.
     */
    List<String> getTags(Connection conn, UUID documentId) throws SQLException;
    
    /**
     * Finds all documents associated with a particular tag string.
     */
    List<Document> findByTag(Connection conn, String tag) throws SQLException;
}
