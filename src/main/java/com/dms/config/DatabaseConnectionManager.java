package com.dms.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DatabaseConnectionManager implements the Singleton Pattern to ensure there is
 * only a single configuration manager for database connections and to control
 * the connection instantiation to the embedded H2 database.
 * 
 * Thread-safety is achieved using the double-checked locking pattern.
 */
public class DatabaseConnectionManager {
    
    private static volatile DatabaseConnectionManager instance;
    private final String jdbcUrl;
    private final String username;
    private final String password;

    // Private constructor prevents instantiation from other classes (Singleton Pattern)
    private DatabaseConnectionManager() {
        try {
            // Explicitly load the H2 Driver
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("H2 Driver not found in classpath. Ensure Maven dependency is loaded.", e);
        }
        // H2 embedded file-based database. DB_CLOSE_DELAY=-1 keeps the database open
        // as long as the JVM is running, avoiding losing temp tables or schemas.
        this.jdbcUrl = "jdbc:h2:file:./dms_db;DB_CLOSE_DELAY=-1;DEFAULT_LOCK_TIMEOUT=10000;LOCK_MODE=1";
        this.username = "sa";
        this.password = "";
    }

    /**
     * Retrieves the single thread-safe instance of DatabaseConnectionManager.
     */
    public static DatabaseConnectionManager getInstance() {
        if (instance == null) {
            synchronized (DatabaseConnectionManager.class) {
                if (instance == null) {
                    instance = new DatabaseConnectionManager();
                }
            }
        }
        return instance;
    }

    /**
     * Establishes and returns a connection to the embedded database.
     * The caller is responsible for closing this connection (usually via try-with-resources).
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, username, password);
    }
}
