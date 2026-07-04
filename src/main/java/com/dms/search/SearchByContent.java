package com.dms.search;

import com.dms.dao.DocumentDAO;
import com.dms.dao.VersionDAO;
import com.dms.model.Document;
import com.dms.model.DocumentVersion;
import com.dms.storage.FileStorageManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Strategy implementation performing simple substring searches inside physical file contents.
 * Uses Java NIO to read stored file versions and check for keywords.
 */
public class SearchByContent implements SearchStrategy {

    private final DocumentDAO documentDAO;
    private final VersionDAO versionDAO;

    public SearchByContent(DocumentDAO documentDAO, VersionDAO versionDAO) {
        this.documentDAO = documentDAO;
        this.versionDAO = versionDAO;
    }

    @Override
    public List<Document> search(Connection conn, String query) throws SQLException {
        List<Document> allDocs = documentDAO.findAll(conn);
        List<Document> matchingDocs = new ArrayList<>();
        String lowerCaseQuery = query.toLowerCase();

        for (Document doc : allDocs) {
            // Load versions to find the latest version
            List<DocumentVersion> versions = versionDAO.findByDocumentId(conn, doc.getId());
            doc.setVersions(versions);
            
            DocumentVersion latest = doc.getLatestVersion();
            if (latest != null) {
                Path physicalPath = FileStorageManager.getInstance().resolvePath(latest.getFilePath());
                if (Files.exists(physicalPath)) {
                    try {
                        // NIO read String (suitable for text file contents)
                        String content = Files.readString(physicalPath);
                        if (content.toLowerCase().contains(lowerCaseQuery)) {
                            matchingDocs.add(doc);
                        }
                    } catch (IOException e) {
                        // Log warnings to stdout but continue processing other files
                        System.err.println("[ContentSearch] Could not read file content for document: " 
                            + doc.getName() + " version " + latest.getVersionNumber());
                    }
                }
            }
        }
        return matchingDocs;
    }
}
