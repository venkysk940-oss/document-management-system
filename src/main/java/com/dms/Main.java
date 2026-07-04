package com.dms;

import com.dms.cli.DMSConsoleCLI;
import com.dms.config.SchemaInitializer;
import com.dms.dao.AuditDAO;
import com.dms.dao.DocumentDAO;
import com.dms.dao.UserDAO;
import com.dms.dao.VersionDAO;
import com.dms.dao.jdbc.JDBCAuditDAO;
import com.dms.dao.jdbc.JDBCDocumentDAO;
import com.dms.dao.jdbc.JDBCUserDAO;
import com.dms.dao.jdbc.JDBCVersionDAO;
import com.dms.observer.AuditLogger;
import com.dms.observer.EventPublisher;
import com.dms.service.AuditService;
import com.dms.service.DocumentService;
import com.dms.service.SearchService;
import com.dms.service.UserService;

/**
 * Main Entry Point of the Document Management System.
 * Performs database bootstrap, manual dependency injection wiring, observer setup,
 * and launches the user command-line interface.
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("[System Boot] Bootstrapping Database Schema & Default Records...");
        // 1. Initialize embedded database schema & seed initial accounts
        SchemaInitializer.initializeDatabase();

        // 2. Wire Data Access Objects (Manual DI)
        UserDAO userDAO = new JDBCUserDAO();
        DocumentDAO documentDAO = new JDBCDocumentDAO();
        VersionDAO versionDAO = new JDBCVersionDAO();
        AuditDAO auditDAO = new JDBCAuditDAO();

        // 3. Register AuditLogger subscriber to EventPublisher (Observer Pattern)
        AuditLogger auditLogger = new AuditLogger(auditDAO);
        EventPublisher.getInstance().register(auditLogger);

        // 4. Wire Services and inject DAO dependencies manually (avoid frameworks for clean Java portfolio)
        UserService userService = new UserService(userDAO);
        DocumentService documentService = new DocumentService(documentDAO, versionDAO);
        SearchService searchService = new SearchService(documentDAO, versionDAO);
        AuditService auditService = new AuditService(auditDAO);

        // 5. Register shutdown hook for graceful termination of executor threads
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("[System Shutdown] Shutting down background tasks gracefully...");
            EventPublisher.getInstance().shutdown();
        }, "Shutdown-Hook-Thread"));

        // 6. Instantiate and start Console Command Line Menu
        DMSConsoleCLI cli = new DMSConsoleCLI(userService, documentService, searchService, auditService);
        cli.start();
    }
}
