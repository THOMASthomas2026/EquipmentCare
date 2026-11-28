package com.equipmentcare.service;

import com.equipmentcare.database.UserDAO;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.User;

import java.sql.SQLException;
import java.util.List;

/**
 * Admin-only business logic and validation layer for managing user accounts.
 */
public class UserService {

    private final UserDAO userDAO;

    public UserService() {
        this(new UserDAO());
    }

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public List<User> getAllUsers() throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.findAll();
    }

    public User createUser(String fullName, String username, String rawPassword,
                           Role role, String status, Integer technicianId) throws SQLException {
        AccessControlService.requireAdmin();
        validateCommonFields(fullName, username, role, status, technicianId, null);

        if (rawPassword == null || rawPassword.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters long.");
        }

        Integer normalizedTechId = role == Role.TECHNICIAN ? technicianId : null;
        User user = new User(
                fullName.trim(),
                username.trim().toLowerCase(),
                AuthService.hashPassword(rawPassword),
                role,
                normalizeStatus(status),
                normalizedTechId
        );
        return userDAO.insert(user);
    }

    public boolean updateUser(int userId, String fullName, String username, String optionalNewPassword,
                              Role role, String status, Integer technicianId) throws SQLException {
        User admin = AccessControlService.requireAdmin();
        if (userId <= 0) {
            throw new IllegalArgumentException("Please select an existing user to update.");
        }

        User existing = userDAO.findById(userId);
        if (existing == null) {
            throw new IllegalArgumentException("Selected user account no longer exists.");
        }

        validateCommonFields(fullName, username, role, status, technicianId, userId);

        String normalizedStatus = normalizeStatus(status);
        if (userId == admin.getId()) {
            if (User.STATUS_DISABLED.equals(normalizedStatus)) {
                throw new IllegalArgumentException("You cannot disable your own administrator account.");
            }
            if (role != Role.ADMIN) {
                throw new IllegalArgumentException("You cannot remove your own administrator role.");
            }
        }

        String passwordHash = existing.getPasswordHash();
        if (optionalNewPassword != null && !optionalNewPassword.isBlank()) {
            if (optionalNewPassword.length() < 4) {
                throw new IllegalArgumentException("New password must be at least 4 characters long.");
            }
            passwordHash = AuthService.hashPassword(optionalNewPassword);
        }

        existing.setFullName(fullName.trim());
        existing.setUsername(username.trim().toLowerCase());
        existing.setPasswordHash(passwordHash);
        existing.setRole(role);
        existing.setStatus(normalizedStatus);
        existing.setTechnicianId(role == Role.TECHNICIAN ? technicianId : null);

        return userDAO.update(existing);
    }

    public boolean setAccountStatus(int userId, String status) throws SQLException {
        User admin = AccessControlService.requireAdmin();
        String normalizedStatus = normalizeStatus(status);
        if (userId == admin.getId() && User.STATUS_DISABLED.equals(normalizedStatus)) {
            throw new IllegalArgumentException("You cannot disable your own active administrator session.");
        }
        return userDAO.updateStatus(userId, normalizedStatus);
    }

    public int getTotalUserCount() throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.countAll();
    }

    public int getUserCountByRole(Role role) throws SQLException {
        AccessControlService.requireAdmin();
        return userDAO.countByRole(role);
    }

    private void validateCommonFields(String fullName, String username, Role role,
                                      String status, Integer technicianId, Integer excludeUserId)
            throws SQLException {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        String trimmedUser = username.trim();
        if (trimmedUser.length() < 3 || trimmedUser.contains(" ")) {
            throw new IllegalArgumentException("Username must be at least 3 characters without spaces.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Role is required.");
        }
        normalizeStatus(status);

        if (userDAO.existsByUsername(trimmedUser, excludeUserId)) {
            throw new IllegalArgumentException("Username '" + trimmedUser + "' is already taken.");
        }

        if (role == Role.TECHNICIAN) {
            if (technicianId == null || technicianId <= 0) {
                throw new IllegalArgumentException(
                        "A Technician user account must be linked to a Technician profile.");
            }
            if (userDAO.isTechnicianLinkedToOtherUser(technicianId, excludeUserId)) {
                throw new IllegalArgumentException(
                        "The selected technician profile is already linked to another user account.");
            }
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Account status is required.");
        }
        String upper = status.trim().toUpperCase();
        if (!User.STATUS_ACTIVE.equals(upper) && !User.STATUS_DISABLED.equals(upper)) {
            throw new IllegalArgumentException("Account status must be ACTIVE or DISABLED.");
        }
        return upper;
    }
}
