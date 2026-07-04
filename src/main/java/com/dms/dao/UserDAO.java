package com.dms.dao;

import com.dms.model.User;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Data Access Object (DAO) interface for managing User persistence.
 */
public interface UserDAO {
    
    /**
     * Inserts a new User into the database.
     */
    void create(Connection conn, User user) throws SQLException;
    
    /**
     * Finds a User by their unique ID.
     */
    Optional<User> findById(Connection conn, int id) throws SQLException;
    
    /**
     * Finds a User by their unique username. Useful for login authentication.
     */
    Optional<User> findByUsername(Connection conn, String username) throws SQLException;
}
