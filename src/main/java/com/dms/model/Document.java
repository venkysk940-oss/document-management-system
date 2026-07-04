package com.dms.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Domain model representing a Document metadata wrapper.
 * A document can have multiple version entries and tag strings associated with it.
 */
public class Document {
    private UUID id;
    private String name;
    private int createdBy;
    private LocalDateTime createdAt;
    
    // Associations
    private List<DocumentVersion> versions = new ArrayList<>();
    private List<String> tags = new ArrayList<>();

    public Document() {}

    public Document(UUID id, String name, int createdBy, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(int createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<DocumentVersion> getVersions() {
        return versions;
    }

    public void setVersions(List<DocumentVersion> versions) {
        this.versions = versions;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    /**
     * Helper to retrieve the latest version details of this document.
     * Returns null if no versions exist.
     */
    public DocumentVersion getLatestVersion() {
        if (versions == null || versions.isEmpty()) {
            return null;
        }
        // Get version with the highest version number
        DocumentVersion latest = versions.get(0);
        for (DocumentVersion dv : versions) {
            if (dv.getVersionNumber() > latest.getVersionNumber()) {
                latest = dv;
            }
        }
        return latest;
    }

    @Override
    public String toString() {
        return "Document{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", createdBy=" + createdBy +
                ", createdAt=" + createdAt +
                ", tags=" + tags +
                ", latestVersion=" + (getLatestVersion() != null ? getLatestVersion().getVersionNumber() : "none") +
                '}';
    }
}
