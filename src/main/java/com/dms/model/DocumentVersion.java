package com.dms.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain model representing a single version of a Document.
 */
public class DocumentVersion {
    private UUID id;
    private UUID documentId;
    private int versionNumber;
    private String filePath;
    private String checksum;
    private int uploadedBy;
    private LocalDateTime uploadedAt;

    public DocumentVersion() {}

    public DocumentVersion(UUID id, UUID documentId, int versionNumber, String filePath, String checksum, int uploadedBy, LocalDateTime uploadedAt) {
        this.id = id;
        this.documentId = documentId;
        this.versionNumber = versionNumber;
        this.filePath = filePath;
        this.checksum = checksum;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = uploadedAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public void setDocumentId(UUID documentId) {
        this.documentId = documentId;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(int versionNumber) {
        this.versionNumber = versionNumber;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getChecksum() {
        return checksum;
    }

    public void setChecksum(String checksum) {
        this.checksum = checksum;
    }

    public int getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(int uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    @Override
    public String toString() {
        return "DocumentVersion{" +
                "id=" + id +
                ", documentId=" + documentId +
                ", versionNumber=" + versionNumber +
                ", filePath='" + filePath + '\'' +
                ", checksum='" + checksum + '\'' +
                ", uploadedBy=" + uploadedBy +
                ", uploadedAt=" + uploadedAt +
                '}';
    }
}
