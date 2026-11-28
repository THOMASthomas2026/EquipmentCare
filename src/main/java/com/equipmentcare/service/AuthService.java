package com.equipmentcare.service;

import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.User;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.SQLException;
import java.util.Base64;

/**
 * Database-backed authentication and session management service with salted password hashing.
 *
 * <p>Demo credentials are seeded for university demonstration purposes and should not be
 * mistaken for a production enterprise identity provider.
 */
public final class AuthService {

    public static final String DEMO_ADMIN_USERNAME = "admin";
    public static final String DEMO_ADMIN_PASSWORD = "admin123";
    public static final String DEMO_TECH_USERNAME = "tech";
    public static final String DEMO_TECH_PASSWORD = "tech123";
    public static final String DEMO_STUDENT_USERNAME = "student";
    public static final String DEMO_STUDENT_PASSWORD = "student123";

    // Preserved aliases for convenience
    public static final String DEMO_USERNAME = DEMO_ADMIN_USERNAME;
    public static final String DEMO_PASSWORD = DEMO_ADMIN_PASSWORD;

    private static final int PBKDF2_ITERATIONS = 5000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static volatile User authenticatedUser;

    private AuthService() {
    }

    /**
     * Authenticates a user against the SQLite {@code users} table.
     *
     * @return {@code true} if credentials match an ACTIVE account; {@code false} if credentials are invalid
     * @throws IllegalArgumentException if fields are blank or the account is DISABLED
     * @throws SQLException if a database error occurs
     */
    public static boolean login(String username, String password) throws SQLException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Please enter your username.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Please enter your password.");
        }

        UserDAO userDAO = new UserDAO();
        User user = userDAO.findByUsername(username.trim());
        if (user == null || !verifyPassword(password, user.getPasswordHash())) {
            return false;
        }
        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    "This account is disabled. Please contact an administrator.");
        }

        authenticatedUser = user;
        return true;
    }

    /**
     * Clears the current authenticated session.
     */
    public static void logout() {
        authenticatedUser = null;
    }

    public static boolean isAuthenticated() {
        return authenticatedUser != null;
    }

    public static User getCurrentUser() {
        return authenticatedUser;
    }

    public static String getCurrentUsername() {
        return authenticatedUser != null ? authenticatedUser.getUsername() : null;
    }

    public static Role getCurrentRole() {
        return authenticatedUser != null ? authenticatedUser.getRole() : null;
    }

    /**
     * Guards protected navigation targets when no user is authenticated.
     */
    public static void requireAuthenticated() {
        if (!isAuthenticated()) {
            throw new SecurityException("Authentication required before accessing this screen.");
        }
    }

    /**
     * Creates a salted PBKDF2-HMAC-SHA256 hash encoded as {@code saltBase64:hashBase64}.
     */
    public static String hashPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(rawPassword.toCharArray(), salt);
        return Base64.getEncoder().encodeToString(salt)
                + ":"
                + Base64.getEncoder().encodeToString(hash);
    }

    /**
     * Verifies a plaintext password against a stored {@code saltBase64:hashBase64} value.
     */
    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || !storedHash.contains(":")) {
            return false;
        }
        String[] parts = storedHash.split(":", 2);
        try {
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expected = Base64.getDecoder().decode(parts[1]);
            byte[] actual = pbkdf2(rawPassword.toCharArray(), salt);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Password hashing algorithm unavailable.", e);
        }
    }
}
