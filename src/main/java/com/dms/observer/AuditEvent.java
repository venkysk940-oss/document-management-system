package com.dms.observer;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event object carrying data related to actions performed on documents
 * inside the system (e.g., UPLOAD, VIEW, EDIT, DELETE, RESTORE).
 */
public class AuditEvent {
    private final String action;
    private final UUID documentId;
    private final int userId;
    private final String details;
    private final LocalDateTime timestamp;

    public AuditEvent(String action, UUID documentId, int userId, String details) {
        this.action = action;
        this.documentId = documentId;
        this.userId = userId;
        this.details = details;
        this.timestamp = LocalDateTime.now();
    }

    public String getAction() {
        return action;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public int getUserId() {
        return userId;
    }

    public String getDetails() {
        return details;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
