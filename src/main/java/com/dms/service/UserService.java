package com.dms.service;

import com.dms.config.DatabaseConnectionManager;
import com.dms.config.SchemaInitializer;
import com.dms.dao.UserDAO;
import com.dms.exception.DuplicateUserException;
import com.dms.exception.UnauthorizedActionException;
import com.dms.exception.UserNotFoundException;
import com.dms.model.Role;
import com.dms.model.User;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Service managing User lifecycle and security.
 * Enforces RBAC permissions at the service layer prior to DAO interactions.
 */
public class UserService {

    private final UserDAO userDAO;

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Authenticates a user against their stored password hash.
     * 
     * @return User object if credentials are correct
     * @throws UserNotFoundException if username is not found or password fails
     */
    public User authenticate(String username, String password) {
        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            Optional<User> userOpt = userDAO.findByUsername(conn, username);
            if (userOpt.isEmpty()) {
                throw new UserNotFoundException("Invalid username or password.");
            }
            
            User user = userOpt.get();
            String hashedInput = SchemaInitializer.hashPassword(password);
            if (!user.getPasswordHash().equals(hashedInput)) {
                throw new UserNotFoundException("Invalid username or password.");
            }
            return user;
        } catch (SQLException e) {
            throw new RuntimeException("Authentication failed due to database query error", e);
        }
    }

    /**
     * Registers a new user. Enforces RBAC: Only ADMIN role can perform this operation.
     * 
     * @param actingUser The logged-in user initiating registration
     * @return The newly created User
     * @throws UnauthorizedActionException if the acting user is not an ADMIN
     * @throws DuplicateUserException if the username already exists
     */
    public User registerUser(User actingUser, String username, String password, Role role) {
        // Enforce role-based access control (RBAC) in the service layer
        if (actingUser == null || actingUser.getRole() != Role.ADMIN) {
            throw new UnauthorizedActionException("Access Denied: Only ADMIN users can register new users in the system.");
        }

        try (Connection conn = DatabaseConnectionManager.getInstance().getConnection()) {
            conn.setAutoCommit(false); // Transaction boundaries
            try {
                Optional<User> existing = userDAO.findByUsername(conn, username);
                if (existing.isPresent()) {
                    throw new DuplicateUserException("The username '" + username + "' is already taken.");
                }

                User newUser = new User();
                newUser.setUsername(username);
                newUser.setPasswordHash(SchemaInitializer.hashPassword(password));
                newUser.setRole(role);

                userDAO.create(conn, newUser);
                conn.commit();
                return newUser;
            } catch (Exception e) {
                conn.rollback();
                throw e; // Reraise custom exceptions or SQL states
            }
        } catch (SQLException e) {
            throw new RuntimeException("User registration database transaction failed", e);
        }
    }
}
