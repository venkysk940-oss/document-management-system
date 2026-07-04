package com.dms.cli;

import com.dms.exception.DMSException;
import com.dms.model.Document;
import com.dms.model.DocumentVersion;
import com.dms.model.Role;
import com.dms.model.User;
import com.dms.model.AuditLogEntry;
import com.dms.search.SearchByContent;
import com.dms.search.SearchByName;
import com.dms.search.SearchByTag;
import com.dms.search.SearchStrategy;
import com.dms.service.AuditService;
import com.dms.service.DocumentService;
import com.dms.service.SearchService;
import com.dms.service.UserService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

/**
 * Menu-driven command-line interface for interacting with the Document Management System.
 */
public class DMSConsoleCLI {

    private final UserService userService;
    private final DocumentService documentService;
    private final SearchService searchService;
    private final AuditService auditService;
    
    private final Scanner scanner;
    private User currentUser;

    public DMSConsoleCLI(UserService userService, DocumentService documentService,
                         SearchService searchService, AuditService auditService) {
        this.userService = userService;
        this.documentService = documentService;
        this.searchService = searchService;
        this.auditService = auditService;
        this.scanner = new Scanner(System.in);
    }

    /**
     * Entry point for running the CLI menu loop.
     */
    public void start() {
        System.out.println("==================================================");
        System.out.println("   Welcome to Document Management System (DMS)   ");
        System.out.println("==================================================");

        boolean running = true;
        while (running) {
            if (currentUser == null) {
                running = showLoginMenu();
            } else {
                showMainMenu();
            }
        }
        System.out.println("Goodbye!");
    }

    private boolean showLoginMenu() {
        System.out.println("\n--- Welcome Menu ---");
        System.out.println("1. Login");
        System.out.println("2. Exit");
        System.out.print("Select an option: ");
        
        String choice = readInput();
        switch (choice) {
            case "1":
                performLogin();
                return true;
            case "2":
                return false;
            default:
                System.out.println("Invalid selection. Please enter 1 or 2.");
                return true;
        }
    }

    private void performLogin() {
        System.out.print("Username: ");
        String username = readInput();
        System.out.print("Password: ");
        String password = readInput();

        try {
            currentUser = userService.authenticate(username, password);
            System.out.println("\n>>> Login successful! Welcome back, " + currentUser.getUsername() + " (" + currentUser.getRole() + ")");
        } catch (DMSException e) {
            System.out.println("\n[Login Error] " + e.getMessage());
        }
    }

    private void showMainMenu() {
        System.out.println("\n=============================================");
        System.out.println(" DMS Main Menu - User: " + currentUser.getUsername() + " (" + currentUser.getRole() + ")");
        System.out.println("=============================================");
        
        System.out.println("1. List All Documents");
        System.out.println("2. Search Documents");
        System.out.println("3. Download & Read Document Version");
        System.out.println("4. Upload New Document");
        System.out.println("5. Upload New Version of a Document");
        System.out.println("6. Manage Document Tags");
        System.out.println("7. Restore Previous Version");
        System.out.println("8. Generate Sample Test File");
        
        // Admin-only menu operations
        if (currentUser.getRole() == Role.ADMIN) {
            System.out.println("9. Delete Document (ADMIN Only)");
            System.out.println("10. Register New User (ADMIN Only)");
            System.out.println("11. View System Audit Logs (ADMIN Only)");
        }
        System.out.println("12. Logout");
        System.out.print("Select an option: ");

        String choice = readInput();
        try {
            switch (choice) {
                case "1":
                    listDocuments();
                    break;
                case "2":
                    searchDocuments();
                    break;
                case "3":
                    downloadAndReadDocument();
                    break;
                case "4":
                    uploadDocument();
                    break;
                case "5":
                    uploadNewVersion();
                    break;
                case "6":
                    manageTags();
                    break;
                case "7":
                    restoreVersion();
                    break;
                case "8":
                    generateSampleFile();
                    break;
                case "9":
                    if (currentUser.getRole() == Role.ADMIN) {
                        deleteDocument();
                    } else {
                        System.out.println("Invalid option.");
                    }
                    break;
                case "10":
                    if (currentUser.getRole() == Role.ADMIN) {
                        registerUser();
                    } else {
                        System.out.println("Invalid option.");
                    }
                    break;
                case "11":
                    if (currentUser.getRole() == Role.ADMIN) {
                        viewAuditLogs();
                    } else {
                        System.out.println("Invalid option.");
                    }
                    break;
                case "12":
                    currentUser = null;
                    System.out.println("Logged out successfully.");
                    break;
                default:
                    System.out.println("Invalid option. Please choose from the list.");
            }
        } catch (DMSException e) {
            System.out.println("\n[Operation Failed] Permission or Business rule breach: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("\n[Error] System encountered an unexpected issue: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void listDocuments() {
        System.out.println("\n--- Document List ---");
        List<Document> docs = documentService.getAllDocuments(currentUser);
        if (docs.isEmpty()) {
            System.out.println("No documents stored in the system.");
            return;
        }
        displayDocumentsTable(docs);
    }

    private void searchDocuments() {
        System.out.println("\n--- Search Options ---");
        System.out.println("1. Search by Filename Substring");
        System.out.println("2. Search by Tag (exact, case-insensitive)");
        System.out.println("3. Search by Substring Content (NIO reading latest versions)");
        System.out.print("Select search strategy: ");
        
        String strategyChoice = readInput();
        SearchStrategy strategy;
        switch (strategyChoice) {
            case "1":
                strategy = new SearchByName();
                break;
            case "2":
                strategy = new SearchByTag(documentService.getClass() == null ? null : new com.dms.dao.jdbc.JDBCDocumentDAO()); // Quick instantiation
                break;
            case "3":
                strategy = new SearchByContent(new com.dms.dao.jdbc.JDBCDocumentDAO(), new com.dms.dao.jdbc.JDBCVersionDAO());
                break;
            default:
                System.out.println("Invalid strategy choice. Returning to menu.");
                return;
        }

        System.out.print("Enter search query string: ");
        String query = readInput();

        List<Document> matches = searchService.search(currentUser, strategy, query);
        System.out.println("\n--- Search Results (" + matches.size() + " matches) ---");
        if (matches.isEmpty()) {
            System.out.println("No matching documents found.");
        } else {
            displayDocumentsTable(matches);
        }
    }

    private void downloadAndReadDocument() {
        System.out.print("Enter Document UUID: ");
        String idInput = readInput();
        UUID docId;
        try {
            docId = UUID.fromString(idInput);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid UUID format.");
            return;
        }

        // Show metadata first
        Document doc = documentService.getDocument(currentUser, docId);
        System.out.println("\nDocument: " + doc.getName());
        System.out.println("Versions available:");
        for (DocumentVersion dv : doc.getVersions()) {
            System.out.println("  - Version: " + dv.getVersionNumber() + " (Uploaded: " + dv.getUploadedAt() + ", SHA-256: " + dv.getChecksum() + ")");
        }

        System.out.print("Enter Version Number to download/read: ");
        String versionInput = readInput();
        int versionNum;
        try {
            versionNum = Integer.parseInt(versionInput);
        } catch (NumberFormatException e) {
            System.out.println("Invalid version number.");
            return;
        }

        Path file = documentService.downloadVersion(currentUser, docId, versionNum);
        System.out.println("\n[SUCCESS] File verified for integrity against checksum database record!");
        System.out.println("Local absolute path: " + file.toAbsolutePath());
        
        System.out.println("\n--- File Content Output ---");
        try {
            String content = Files.readString(file);
            System.out.println(content);
        } catch (IOException e) {
            System.out.println("Could not display text file content: " + e.getMessage());
        }
        System.out.println("---------------------------");
    }

    private void uploadDocument() {
        System.out.print("Enter local absolute or relative source file path: ");
        String pathStr = readInput();
        Path sourceFile = Paths.get(pathStr);
        if (!Files.exists(sourceFile)) {
            System.out.println("Error: Source file does not exist at path: " + sourceFile.toAbsolutePath());
            return;
        }

        System.out.print("Enter document system name (e.g. tutorial.txt): ");
        String name = readInput();
        if (name.trim().isEmpty()) {
            name = sourceFile.getFileName().toString();
        }

        System.out.print("Enter tags (comma separated, e.g. java, guide, work): ");
        String tagsInput = readInput();
        List<String> tags = new ArrayList<>();
        if (!tagsInput.trim().isEmpty()) {
            tags = Arrays.asList(tagsInput.split(","));
        }

        Document doc = documentService.uploadDocument(currentUser, name, sourceFile, tags);
        System.out.println("\n>>> Document uploaded successfully!");
        System.out.println("Assigned Document UUID: " + doc.getId());
    }

    private void uploadNewVersion() {
        System.out.print("Enter Document UUID to update: ");
        String idInput = readInput();
        UUID docId;
        try {
            docId = UUID.fromString(idInput);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid UUID format.");
            return;
        }

        System.out.print("Enter local file path containing new version contents: ");
        String pathStr = readInput();
        Path sourceFile = Paths.get(pathStr);
        if (!Files.exists(sourceFile)) {
            System.out.println("Error: Source file does not exist.");
            return;
        }

        System.out.print("Enter filename for this version (leave empty to keep original): ");
        String filename = readInput();
        if (filename.trim().isEmpty()) {
            filename = sourceFile.getFileName().toString();
        }

        DocumentVersion version = documentService.uploadNewVersion(currentUser, docId, sourceFile, filename);
        System.out.println("\n>>> New version v" + version.getVersionNumber() + " uploaded successfully!");
    }

    private void manageTags() {
        System.out.print("Enter Document UUID: ");
        String idInput = readInput();
        UUID docId;
        try {
            docId = UUID.fromString(idInput);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid UUID format.");
            return;
        }

        Document doc = documentService.getDocument(currentUser, docId);
        System.out.println("Current tags on '" + doc.getName() + "': " + doc.getTags());

        System.out.println("1. Add Tag");
        System.out.println("2. Remove Tag");
        System.out.print("Choose action: ");
        String tagAction = readInput();

        if ("1".equals(tagAction)) {
            System.out.print("Enter tag to add: ");
            String tag = readInput();
            documentService.addTag(currentUser, docId, tag);
            System.out.println("Tag added.");
        } else if ("2".equals(tagAction)) {
            System.out.print("Enter tag to remove: ");
            String tag = readInput();
            documentService.removeTag(currentUser, docId, tag);
            System.out.println("Tag removed.");
        } else {
            System.out.println("Invalid action.");
        }
    }

    private void restoreVersion() {
        System.out.print("Enter Document UUID to restore: ");
        String idInput = readInput();
        UUID docId;
        try {
            docId = UUID.fromString(idInput);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid UUID format.");
            return;
        }

        System.out.print("Enter version number to restore content from: ");
        String versionInput = readInput();
        int versionNum;
        try {
            versionNum = Integer.parseInt(versionInput);
        } catch (NumberFormatException e) {
            System.out.println("Invalid version number.");
            return;
        }

        DocumentVersion newHead = documentService.restoreVersion(currentUser, docId, versionNum);
        System.out.println("\n>>> Version v" + versionNum + " successfully copied and checked in as new version v" + newHead.getVersionNumber());
    }

    private void deleteDocument() {
        System.out.print("Enter Document UUID to DELETE: ");
        String idInput = readInput();
        UUID docId;
        try {
            docId = UUID.fromString(idInput);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid UUID.");
            return;
        }

        System.out.print("ARE YOU SURE? This deletes the metadata and all files on disk. (Type YES to confirm): ");
        String confirm = readInput();
        if ("YES".equalsIgnoreCase(confirm)) {
            documentService.deleteDocument(currentUser, docId);
            System.out.println("Document deleted successfully.");
        } else {
            System.out.println("Delete aborted.");
        }
    }

    private void registerUser() {
        System.out.print("New Username: ");
        String username = readInput();
        System.out.print("New Password: ");
        String password = readInput();
        System.out.println("Select Role:");
        System.out.println("1. ADMIN");
        System.out.println("2. EDITOR");
        System.out.println("3. VIEWER");
        System.out.print("Choice: ");
        String roleChoice = readInput();

        Role role;
        switch (roleChoice) {
            case "1":
                role = Role.ADMIN;
                break;
            case "2":
                role = Role.EDITOR;
                break;
            case "3":
                role = Role.VIEWER;
                break;
            default:
                System.out.println("Invalid role choice. Aborting registration.");
                return;
        }

        User registered = userService.registerUser(currentUser, username, password, role);
        System.out.println("\n>>> User registered successfully! ID: " + registered.getId() + ", Username: " + registered.getUsername());
    }

    private void viewAuditLogs() {
        System.out.println("\n--- System Audit Logs (Newest First) ---");
        List<AuditLogEntry> logs = auditService.getAuditLogs(currentUser);
        if (logs.isEmpty()) {
            System.out.println("No system events recorded.");
            return;
        }
        
        System.out.printf("%-5s | %-15s | %-36s | %-7s | %-50s | %-20s\n", 
                "ID", "ACTION", "DOCUMENT ID", "USER ID", "DETAILS", "TIMESTAMP");
        System.out.println("-----------------------------------------------------------------------------------------------------------------------------");
        for (AuditLogEntry log : logs) {
            System.out.printf("%-5d | %-15s | %-36s | %-7d | %-50s | %-20s\n",
                    log.getId(),
                    log.getAction(),
                    log.getDocumentId() != null ? log.getDocumentId().toString() : "N/A",
                    log.getUserId(),
                    log.getDetails().length() > 50 ? log.getDetails().substring(0, 47) + "..." : log.getDetails(),
                    log.getTimestamp()
            );
        }
    }

    private void generateSampleFile() {
        System.out.print("Enter file name (e.g. test.txt): ");
        String name = readInput();
        if (name.trim().isEmpty()) {
            name = "test.txt";
        }
        System.out.print("Enter file text content: ");
        String content = readInput();

        Path path = Paths.get(name);
        try {
            Files.writeString(path, content);
            System.out.println("\n>>> Success! Sample test file generated in project folder: " + path.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Error generating local file: " + e.getMessage());
        }
    }

    private void displayDocumentsTable(List<Document> documents) {
        System.out.printf("%-36s | %-20s | %-12s | %-25s | %-20s\n", 
                "DOCUMENT UUID", "NAME", "LATEST VER", "TAGS", "CREATED AT");
        System.out.println("-------------------------------------------------------------------------------------------------------------------");
        for (Document doc : documents) {
            DocumentVersion latest = doc.getLatestVersion();
            int verNum = latest != null ? latest.getVersionNumber() : 0;
            System.out.printf("%-36s | %-20s | %-12s | %-25s | %-20s\n",
                    doc.getId(),
                    doc.getName().length() > 20 ? doc.getName().substring(0, 17) + "..." : doc.getName(),
                    "v" + verNum,
                    doc.getTags().toString(),
                    doc.getCreatedAt()
            );
        }
    }

    private String readInput() {
        if (scanner.hasNextLine()) {
            return scanner.nextLine().trim();
        }
        return "";
    }
}
