package com.dms.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain model representing an audit log record stored in the database.
 */
public class AuditLogEntry {
    private int id;
    private String action;
    private UUID documentId;
    private int userId;
    private String details;
    private LocalDateTime timestamp;

    public AuditLogEntry() {}

    public AuditLogEntry(int id, String action, UUID documentId, int userId, String details, LocalDateTime timestamp) {
        this.id = id;
        this.action = action;
        this.documentId = documentId;
        this.userId = userId;
        this.details = details;
        this.timestamp = timestamp;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public void setDocumentId(UUID documentId) {
        this.documentId = documentId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return "AuditLogEntry{" +
                "id=" + id +
                ", action='" + action + '\'' +
                ", documentId=" + documentId +
                ", userId=" + userId +
                ", details='" + details + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
