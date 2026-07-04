package com.dms.service;

import com.dms.config.SchemaInitializer;
import com.dms.dao.DocumentDAO;
import com.dms.dao.VersionDAO;
import com.dms.dao.jdbc.JDBCDocumentDAO;
import com.dms.dao.jdbc.JDBCVersionDAO;
import com.dms.exception.UnauthorizedActionException;
import com.dms.model.Document;
import com.dms.model.Role;
import com.dms.model.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test class testing the Service layer business logic.
 * Demonstrates role-based permission enforcement (RBAC) and concurrent upload safety (multi-threading).
 */
public class DocumentServiceTest {

    private static DocumentService documentService;

    @BeforeAll
    public static void setUp() {
        // Setup database schema and ConnectionManager
        SchemaInitializer.initializeDatabase();
        
        DocumentDAO documentDAO = new JDBCDocumentDAO();
        VersionDAO versionDAO = new JDBCVersionDAO();
        documentService = new DocumentService(documentDAO, versionDAO);
    }

    /**
     * Verifies that a user with the role VIEWER is prohibited from uploading documents.
     */
    @Test
    public void testRolePermissions_ViewerCannotUpload() throws IOException {
        User viewer = new User(3, "viewer", "viewerHash", Role.VIEWER);
        Path tempFile = Files.createTempFile("test_permissions", ".txt");
        Files.writeString(tempFile, "Viewer test file content.");

        try {
            assertThrows(UnauthorizedActionException.class, () -> {
                documentService.uploadDocument(viewer, "unauthorized.txt", tempFile, Collections.emptyList());
            });
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    /**
     * Validates concurrent upload handling.
     * Fires multiple threads uploading new versions of the same document simultaneously.
     * Verifies that the retry-loop logic + DB unique constraints resolve without throwing exceptions.
     */
    @Test
    public void testConcurrentUploadSafety() throws Exception {
        User admin = new User(1, "admin", "adminHash", Role.ADMIN);
        
        // 1. Upload the base document (creates version 1)
        Path baseTempFile = Files.createTempFile("base_document", ".txt");
        Files.writeString(baseTempFile, "Base Document Version 1");
        Document doc = documentService.uploadDocument(admin, "concurrent_document.txt", baseTempFile, Collections.emptyList());
        UUID docId = doc.getId();

        // 2. Start threads to upload new versions in parallel
        int threadCount = 4;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(threadCount);
        List<Exception> errors = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            executor.submit(() -> {
                try {
                    startLatch.await(); // wait for concurrent release signal
                    
                    Path verTempFile = Files.createTempFile("ver_" + index + "_", ".txt");
                    Files.writeString(verTempFile, "Content from concurrent thread " + index);
                    
                    documentService.uploadNewVersion(admin, docId, verTempFile, "concurrent_document.txt");
                    Files.deleteIfExists(verTempFile);
                } catch (Exception e) {
                    errors.add(e);
                } finally {
                    finishLatch.countDown();
                }
            });
        }

        // Trigger execution concurrently
        startLatch.countDown();
        
        // Wait for all threads to terminate
        boolean completed = finishLatch.await(8, TimeUnit.SECONDS);
        executor.shutdown();

        // 3. Assertions
        assertTrue(completed, "Concurrency test timed out before finishing all threads.");
        assertTrue(errors.isEmpty(), "Concurrent uploads threw exceptions: " + errors);

        // Fetch doc details to verify that we successfully created 1 (base) + 4 (threads) = 5 versions sequentially
        Document updatedDoc = documentService.getDocument(admin, docId);
        assertEquals(1 + threadCount, updatedDoc.getVersions().size(), 
            "The document version count must be equal to base + concurrent thread count");

        // 4. Cleanup files and DB entries
        Files.deleteIfExists(baseTempFile);
        documentService.deleteDocument(admin, docId);
    }
}
