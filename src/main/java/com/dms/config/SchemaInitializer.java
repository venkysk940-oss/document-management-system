package com.dms.config;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * Handles database schema creation on application startup and seeds default
 * users (ADMIN, EDITOR, VIEWER) for testing and evaluation purposes.
 */
public class SchemaInitializer {

    /**
     * Reads schema.sql, executes all tables creation statements, and seeds users.
     */
    public static void initializeDatabase() {
        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            String schemaSql = readSchemaSql();
            try (Statement stmt = conn.createStatement()) {
                // Split SQL script by semicolons to execute individual statements
                // Simple parser that handles typical lines, but filtering out SQL comments is safer
                String[] lines = schemaSql.split("\n");
                StringBuilder cleanSql = new StringBuilder();
                for (String line : lines) {
                    String trimmed = line.trim();
                    if (!trimmed.startsWith("--") && !trimmed.isEmpty()) {
                        cleanSql.append(line).append("\n");
                    }
                }
                
                String[] statements = cleanSql.toString().split(";");
                for (String sql : statements) {
                    String trimmedSql = sql.trim();
                    if (!trimmedSql.isEmpty()) {
                        stmt.execute(trimmedSql);
                    }
                }
            }
            
            // Seed the initial users: admin, editor, viewer
            seedDefaultUsers(conn);
            
        } catch (Exception e) {
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    private static String readSchemaSql() {
        try (InputStream is = SchemaInitializer.class.getResourceAsStream("/schema.sql")) {
            if (is == null) {
                throw new IllegalStateException("schema.sql resource not found in classpath. Ensure it resides in src/main/resources/");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to read schema.sql from resources", e);
        }
    }

    private static void seedDefaultUsers(Connection conn) throws Exception {
        String checkUserSql = "SELECT COUNT(*) FROM users WHERE username = ?";
        String insertUserSql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?)";

        // Set up three basic users: admin, editor, and viewer with role credentials
        String[][] defaultUsers = {
            {"admin", "admin123", "ADMIN"},
            {"editor", "editor123", "EDITOR"},
            {"viewer", "viewer123", "VIEWER"}
        };

        for (String[] userData : defaultUsers) {
            String username = userData[0];
            String password = userData[1];
            String role = userData[2];

            try (PreparedStatement checkStmt = conn.prepareStatement(checkUserSql)) {
                checkStmt.setString(1, username);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) == 0) {
                        // User does not exist yet. Seed user.
                        String hashedPassword = hashPassword(password);
                        try (PreparedStatement insertStmt = conn.prepareStatement(insertUserSql)) {
                            insertStmt.setString(1, username);
                            insertStmt.setString(2, hashedPassword);
                            insertStmt.setString(3, role);
                            insertStmt.executeUpdate();
                        }
                    }
                }
            }
        }
    }

    /**
     * SHA-256 hashing helper function for securing passwords in database storage.
     */
    public static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedHash.length);
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 cryptographic algorithm not found", e);
        }
    }
}
