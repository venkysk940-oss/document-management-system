package com.dms.service;

import com.dms.config.DatabaseConnectionManager;
import com.dms.dao.DocumentDAO;
import com.dms.dao.VersionDAO;
import com.dms.exception.ConcurrentUploadException;
import com.dms.exception.DMSException;
import com.dms.exception.DocumentNotFoundException;
import com.dms.exception.UnauthorizedActionException;
import com.dms.exception.VersionNotFoundException;
import com.dms.model.Document;
import com.dms.model.DocumentVersion;
import com.dms.model.Role;
import com.dms.model.User;
import com.dms.observer.AuditEvent;
import com.dms.observer.EventPublisher;
import com.dms.storage.FileStorageManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Service orchestrating Document uploads, version control, tagging,
 * and file retrieval. Enforces RBAC constraints and concurrency controls.
 */
public class DocumentService {

    private final DocumentDAO documentDAO;
    private final VersionDAO versionDAO;

    public DocumentService(DocumentDAO documentDAO, VersionDAO versionDAO) {
        this.documentDAO = documentDAO;
        this.versionDAO = versionDAO;
    }

    /**
     * Uploads a new document into the system (creates Version 1).
     * Accessible by: ADMIN, EDITOR
     */
    public Document uploadDocument(User actingUser, String name, Path sourceFilePath, List<String> tags) {
        checkRole(actingUser, Role.ADMIN, Role.EDITOR);

        UUID docId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Create Document Entry
                Document doc = new Document(docId, name, actingUser.getId(), now);
                documentDAO.create(conn, doc);

                // 2. Write Physical file version 1
                FileStorageManager.FileStoreResult result = FileStorageManager.getInstance()
                        .storeFile(docId, 1, name, sourceFilePath);

                // 3. Create Document Version Entry
                DocumentVersion version = new DocumentVersion(
                        UUID.randomUUID(),
                        docId,
                        1,
                        result.getStoredPath(),
                        result.getChecksum(),
                        actingUser.getId(),
                        now
                );
                versionDAO.create(conn, version);

                // 4. Add Tags
                if (tags != null) {
                    for (String tag : tags) {
                        String cleanTag = tag.trim().toLowerCase();
                        if (!cleanTag.isEmpty()) {
                            documentDAO.addTag(conn, docId, cleanTag);
                        }
                    }
                }

                conn.commit();
                
                // 5. Fire Audit Logging Event (Observer Pattern)
                EventPublisher.getInstance().publish(new AuditEvent(
                        "UPLOAD", docId, actingUser.getId(),
                        "Uploaded document: '" + name + "' as version 1."
                ));

                // Populate associations before returning
                doc.getVersions().add(version);
                if (tags != null) {
                    doc.getTags().addAll(tags);
                }
                return doc;
            } catch (Exception e) {
                conn.rollback();
                throw new RuntimeException("Failed to upload document", e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error during upload", e);
        }
    }

    /**
     * Uploads a new version of an existing document.
     * Accessible by: ADMIN, EDITOR
     * Handles concurrent upload collisions gracefully using a retry loop.
     */
    public DocumentVersion uploadNewVersion(User actingUser, UUID documentId, Path sourceFilePath, String filename) {
        checkRole(actingUser, Role.ADMIN, Role.EDITOR);

        int maxRetries = 3;
        int attempt = 0;
        Exception lastException = null;

        while (attempt < maxRetries) {
            attempt++;
            try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
                // Verify document exists
                Optional<Document> docOpt = documentDAO.findById(conn, documentId);
                if (docOpt.isEmpty()) {
                    throw new DocumentNotFoundException("Document with ID " + documentId + " not found.");
                }

                conn.setAutoCommit(false);
                Path storedPhysicalPath = null;
                try {
                    // Compute next version number inside transaction
                    int versionNumber = versionDAO.getNextVersionNumber(conn, documentId);

                    // Write file physically to disk (NIO)
                    FileStorageManager.FileStoreResult result = FileStorageManager.getInstance()
                            .storeFile(documentId, versionNumber, filename, sourceFilePath);
                    storedPhysicalPath = FileStorageManager.getInstance().resolvePath(result.getStoredPath());

                    // Save version details to Database
                    DocumentVersion version = new DocumentVersion(
                            UUID.randomUUID(),
                            documentId,
                            versionNumber,
                            result.getStoredPath(),
                            result.getChecksum(),
                            actingUser.getId(),
                            LocalDateTime.now()
                    );
                    versionDAO.create(conn, version);

                    conn.commit();

                    EventPublisher.getInstance().publish(new AuditEvent(
                            "UPLOAD_VERSION", documentId, actingUser.getId(),
                            "Uploaded new version v" + versionNumber + " of document."
                    ));

                    return version;
                } catch (SQLException e) {
                    conn.rollback();
                    // Clean up physical file on rollback to avoid disk clutter
                    if (storedPhysicalPath != null) {
                        try {
                            Files.deleteIfExists(storedPhysicalPath);
                        } catch (IOException ioEx) {
                            // Suppress write cleanup errors and log
                            System.err.println("Clean-up warning: Failed to delete rollback file: " + ioEx.getMessage());
                        }
                    }
                    
                    // If it is unique constraint violation (SQLState 23505), we sleep and retry
                    if ("23505".equals(e.getSQLState())) {
                        lastException = e;
                        try {
                            Thread.sleep(50); // Small back-off before retrying
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new ConcurrentUploadException("Upload retry interrupted", ie);
                        }
                        continue; // Try next iteration
                    }
                    throw new DMSException("Database error during version upload", e);
                } catch (IOException e) {
                    conn.rollback();
                    if (storedPhysicalPath != null) {
                        try { Files.deleteIfExists(storedPhysicalPath); } catch (IOException ignored) {}
                    }
                    throw new DMSException("I/O error during version file upload", e);
                } catch (Exception e) {
                    conn.rollback();
                    if (storedPhysicalPath != null) {
                        try { Files.deleteIfExists(storedPhysicalPath); } catch (IOException ignored) {}
                    }
                    throw new DMSException("Unexpected error during version upload", e);
                }
            } catch (SQLException e) {
                throw new RuntimeException("Database connection error during version upload", e);
            }
        }

        throw new ConcurrentUploadException(
                "Upload failed after " + maxRetries + " attempts due to concurrent upload version collisions.",
                lastException
        );
    }

    /**
     * Lists all documents.
     * Accessible by: ADMIN, EDITOR, VIEWER
     */
    public List<Document> getAllDocuments(User actingUser) {
        checkRole(actingUser, Role.ADMIN, Role.EDITOR, Role.VIEWER);

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            List<Document> docs = documentDAO.findAll(conn);
            for (Document doc : docs) {
                doc.setVersions(versionDAO.findByDocumentId(conn, doc.getId()));
                doc.setTags(documentDAO.getTags(conn, doc.getId()));
            }
            
            EventPublisher.getInstance().publish(new AuditEvent(
                    "VIEW_ALL", null, actingUser.getId(), "Viewed list of all documents."
            ));
            return docs;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch documents", e);
        }
    }

    /**
     * Fetches a specific document with all its versions and tags.
     * Accessible by: ADMIN, EDITOR, VIEWER
     */
    public Document getDocument(User actingUser, UUID documentId) {
        checkRole(actingUser, Role.ADMIN, Role.EDITOR, Role.VIEWER);

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            Optional<Document> docOpt = documentDAO.findById(conn, documentId);
            if (docOpt.isEmpty()) {
                throw new DocumentNotFoundException("Document with ID " + documentId + " not found.");
            }
            
            Document doc = docOpt.get();
            doc.setVersions(versionDAO.findByDocumentId(conn, documentId));
            doc.setTags(documentDAO.getTags(conn, documentId));

            EventPublisher.getInstance().publish(new AuditEvent(
                    "VIEW", documentId, actingUser.getId(), "Viewed document metadata details."
            ));
            return doc;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to retrieve document metadata", e);
        }
    }

    /**
     * Resolves the absolute path of a specific document version and performs integrity check.
     * Accessible by: ADMIN, EDITOR, VIEWER
     */
    public Path downloadVersion(User actingUser, UUID documentId, int versionNumber) {
        checkRole(actingUser, Role.ADMIN, Role.EDITOR, Role.VIEWER);

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            Optional<DocumentVersion> versionOpt = versionDAO.findByDocumentIdAndVersionNumber(conn, documentId, versionNumber);
            if (versionOpt.isEmpty()) {
                throw new VersionNotFoundException("Document version v" + versionNumber + " not found for document ID " + documentId);
            }

            DocumentVersion version = versionOpt.get();
            Path absolutePath = FileStorageManager.getInstance().resolvePath(version.getFilePath());

            if (!Files.exists(absolutePath)) {
                throw new DMSException("Physical file not found on disk at " + absolutePath);
            }

            // Verify integrity of the file against the checksum stored during upload
            try {
                String calculatedChecksum = FileStorageManager.getInstance().calculateChecksum(absolutePath);
                if (!calculatedChecksum.equalsIgnoreCase(version.getChecksum())) {
                    throw new DMSException("Integrity check failed: File checksum on disk does not match the database checksum.");
                }
            } catch (IOException e) {
                throw new DMSException("Failed to calculate file checksum for integrity check", e);
            }

            EventPublisher.getInstance().publish(new AuditEvent(
                    "DOWNLOAD", documentId, actingUser.getId(),
                    "Downloaded and validated checksum for version v" + versionNumber
            ));

            return absolutePath;
        } catch (SQLException e) {
            throw new RuntimeException("Database error during document download", e);
        }
    }

    /**
     * Deletes a document and all physical file versions on disk.
     * Accessible by: ADMIN
     */
    public void deleteDocument(User actingUser, UUID documentId) {
        checkRole(actingUser, Role.ADMIN);

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            Optional<Document> docOpt = documentDAO.findById(conn, documentId);
            if (docOpt.isEmpty()) {
                throw new DocumentNotFoundException("Document not found: " + documentId);
            }
            Document doc = docOpt.get();

            conn.setAutoCommit(false);
            try {
                // Delete from DB (cascade rules delete tags and version metadata)
                documentDAO.delete(conn, documentId);

                // Delete physical folder on disk (NIO)
                FileStorageManager.getInstance().deleteDocumentDirectory(documentId);

                conn.commit();

                EventPublisher.getInstance().publish(new AuditEvent(
                        "DELETE", documentId, actingUser.getId(),
                        "Deleted document '" + doc.getName() + "' and all physical file versions."
                ));
            } catch (Exception e) {
                conn.rollback();
                throw new RuntimeException("Failed to delete document and associated files", e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database connection error during delete", e);
        }
    }

    /**
     * Adds a tag to a document.
     * Accessible by: ADMIN, EDITOR
     */
    public void addTag(User actingUser, UUID documentId, String tag) {
        checkRole(actingUser, Role.ADMIN, Role.EDITOR);

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            Optional<Document> docOpt = documentDAO.findById(conn, documentId);
            if (docOpt.isEmpty()) {
                throw new DocumentNotFoundException("Document not found: " + documentId);
            }

            String cleanTag = tag.trim().toLowerCase();
            if (cleanTag.isEmpty()) {
                throw new IllegalArgumentException("Tag name cannot be empty.");
            }

            documentDAO.addTag(conn, documentId, cleanTag);

            EventPublisher.getInstance().publish(new AuditEvent(
                    "TAG_ADD", documentId, actingUser.getId(), "Added tag '" + cleanTag + "'."
            ));
        } catch (SQLException e) {
            throw new RuntimeException("Failed to add tag", e);
        }
    }

    /**
     * Removes a tag from a document.
     * Accessible by: ADMIN, EDITOR
     */
    public void removeTag(User actingUser, UUID documentId, String tag) {
        checkRole(actingUser, Role.ADMIN, Role.EDITOR);

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            Optional<Document> docOpt = documentDAO.findById(conn, documentId);
            if (docOpt.isEmpty()) {
                throw new DocumentNotFoundException("Document not found: " + documentId);
            }

            documentDAO.removeTag(conn, documentId, tag);

            EventPublisher.getInstance().publish(new AuditEvent(
                    "TAG_REMOVE", documentId, actingUser.getId(), "Removed tag '" + tag + "'."
            ));
        } catch (SQLException e) {
            throw new RuntimeException("Failed to remove tag", e);
        }
    }

    /**
     * Restores a target version by copying its content into a new head version.
     * Additive history principle (never delete old versions, copy content as new head version).
     * Accessible by: ADMIN, EDITOR
     */
    public DocumentVersion restoreVersion(User actingUser, UUID documentId, int targetVersionNumber) {
        checkRole(actingUser, Role.ADMIN, Role.EDITOR);

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            // Find target version details
            Optional<DocumentVersion> targetOpt = versionDAO.findByDocumentIdAndVersionNumber(conn, documentId, targetVersionNumber);
            if (targetOpt.isEmpty()) {
                throw new VersionNotFoundException("Document version v" + targetVersionNumber + " not found.");
            }
            DocumentVersion targetVersion = targetOpt.get();

            // Find document metadata
            Optional<Document> docOpt = documentDAO.findById(conn, documentId);
            if (docOpt.isEmpty()) {
                throw new DocumentNotFoundException("Document not found: " + documentId);
            }
            Document doc = docOpt.get();

            // Resolve physical paths
            Path targetFile = FileStorageManager.getInstance().resolvePath(targetVersion.getFilePath());
            if (!Files.exists(targetFile)) {
                throw new DMSException("Target physical file for restoration missing: " + targetFile);
            }

            // Upload the target file copy as a new version
            DocumentVersion newVersion = uploadNewVersion(actingUser, documentId, targetFile, doc.getName());

            EventPublisher.getInstance().publish(new AuditEvent(
                    "RESTORE", documentId, actingUser.getId(),
                    "Restored version v" + targetVersionNumber + " as new version v" + newVersion.getVersionNumber()
            ));

            return newVersion;
        } catch (SQLException e) {
            throw new RuntimeException("Database error during version restoration", e);
        }
    }

    /**
     * Helper to validate user permissions.
     */
    private void checkRole(User user, Role... allowedRoles) {
        if (user == null) {
            throw new UnauthorizedActionException("Access Denied: User is not authenticated.");
        }
        for (Role role : allowedRoles) {
            if (user.getRole() == role) {
                return; // Access Granted
            }
        }
        throw new UnauthorizedActionException("Access Denied: User role '" + user.getRole() + "' is unauthorized to perform this action.");
    }
}
