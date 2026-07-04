package com.dms.model;

/**
 * Defines the roles available in the Document Management System (DMS).
 * These roles dictate the operations a user is permitted to perform (RBAC).
 */
public enum Role {
    ADMIN,   // Full administrative rights (delete, view audits, manage users)
    EDITOR,  // Edit rights (upload files, upload new versions, manage tags)
    VIEWER   // Read-only rights (search, download, view metadata)
}
