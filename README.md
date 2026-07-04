# Document Management System (DMS) - Plain Java

A robust, console-based Document Management System (DMS) built using plain **Java 17**, **JDBC**, and an embedded **H2 Database**. Designed to demonstrate Clean Architecture, SOLID principles, design patterns, and secure concurrency handling.

---

## 🏛️ Architecture and Structure

The project follows a classic **layered architecture**, separating concerns to ensure modularity, maintainability, and testability.

### Packages & Responsibilities
- **`com.dms.model`**: Domain models (POJOs) representing business concepts: `User`, `Role`, `Document`, `DocumentVersion`, and `AuditLogEntry`.
- **`com.dms.dao`**: Data Access Object interfaces and JDBC implementations. Responsible for persistent storage queries using raw JDBC (no ORM).
- **`com.dms.service`**: Core business logic layer. Implements business rules and handles Role-Based Access Control (RBAC) prior to executing persistence layer logic.
- **`com.dms.storage`**: FileStorageManager using Java NIO to manage local file writes and integrity validation.
- **`com.dms.search`**: Implementation of the Strategy Pattern for multi-criteria searches.
- **`com.dms.observer`**: Event-driven architecture executing system audit logs on background threads.
- **`com.dms.config`**: Singleton Database connection manager and schema bootstrap scripts.
- **`com.dms.cli`**: A robust menu-driven interface for system interaction.
- **`com.dms.Main`**: System entry point and manual Dependency Injection wiring.

---

## 🧠 Design Patterns

### 1. Singleton Pattern
- **`DatabaseConnectionManager`**: Restricts connection pool config generation to a single instance across the JVM. Uses thread-safe double-checked locking.
- **`FileStorageManager`**: Centralizes file system writing and checksum computation, preventing resource lease collisions.
- **`EventPublisher`**: Manages the application-wide audit log event bus.

### 2. Strategy Pattern
- Used for document search logic. The interface `SearchStrategy` separates search concerns:
  - `SearchByName`: Queries document names in the database using JDBC `LIKE` queries.
  - `SearchByTag`: Queries documents linked to tags in database junction tables.
  - `SearchByContent`: Uses Java NIO to read latest version files and substring-matches content on disk.

### 3. Observer Pattern
- Implemented for asynchronous audit logging.
- `EventPublisher` acts as the Subject.
- `AuditLogger` (subscribing via `AuditObserver`) listens for operations (UPLOAD, RESTORE, DELETE, etc.) and writes records to the `audit_log` database.
- Uses `java.util.concurrent.ExecutorService` to execute DB inserts asynchronously, preventing database I/O from blocking the user thread.

---

## 🛠️ Key Trade-offs and Technical Decisions

### 📁 File-on-Disk vs. BLOB-in-DB
- **Decision**: Stored physical files on disk under a structured path `/storage/{documentId}/v{versionNumber}_{filename}` and saved metadata + SHA-256 checksums in the DB.
- **Reasoning**:
  - *Performance*: Database systems slow down when storing huge binary payload streams (BLOBs), degrading buffer pool performance. Disk files leverage OS page caching and NIO zero-copy transfers.
  - *Backups & Growth*: Decoupling files from DB records allows database scale-out and enables cheap storage solutions (S3, NAS) for actual file payloads.
  - *Integrity*: Solved potential file mismatch issues by recording SHA-256 checksums on upload and validating them upon download.

### 🛢️ H2 Embedded Database
- **Decision**: Used file-based H2 database (`dms_db` local file).
- **Reasoning**:
  - Zero external dependencies or installation overhead, making it highly portable.
  - Supports standard SQL, transactions, constraints, and standard JDBC drivers.

### ⚡ Concurrency Strategy
- **Problem**: Simultaneous uploads of the same document version can create duplicate version numbers.
- **Solution**:
  - Added a unique composite constraint `UNIQUE(document_id, version_number)` to the `document_versions` schema.
  - Implemented a transaction retry mechanism in `DocumentService`. If a database thread throws a unique key constraint exception (`23505`), the transaction rolls back, cleans up disk remnants, backs off for a few milliseconds, increments the version count, and retries.

---

## 🚀 How to Run the Application

### Prerequisites
- Java 17+ Installed.

### Option A: Standard Maven Run (If maven is in PATH)
```bash
# Compile and test
mvn clean test

# Run CLI application
mvn exec:java
```

### Option B: Compiling manually from source folder
If `mvn` command is not in path, you can run compiling scripts or compile via IDE (IntelliJ IDEA, Eclipse, VS Code).

---

## 🔑 Seeding Default Accounts
On boot, the system initializes database tables and seeds three test accounts:

| Username | Password   | Role   | Permissions |
|----------|------------|--------|-------------|
| **admin**  | admin123   | ADMIN  | Upload, download, manage tags, restore versions, view audit logs, delete files, register users |
| **editor** | editor123  | EDITOR | Upload, download, manage tags, restore versions |
| **viewer** | viewer123  | VIEWER | Search documents, list documents, download/read documents |
