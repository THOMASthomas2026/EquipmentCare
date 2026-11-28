package com.equipmentcare;

import com.equipmentcare.database.Database;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("auth-test.db"));
        Database.initialize();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void emptyUsernameOrPasswordThrowsValidationError() {
        assertThrows(IllegalArgumentException.class, () -> AuthService.login("", "admin123"));
        assertThrows(IllegalArgumentException.class, () -> AuthService.login("   ", "admin123"));
        assertThrows(IllegalArgumentException.class, () -> AuthService.login("admin", ""));
        assertThrows(IllegalArgumentException.class, () -> AuthService.login("admin", "   "));
        assertFalse(AuthService.isAuthenticated());
    }

    @Test
    void invalidCredentialsAreRejected() throws SQLException {
        assertFalse(AuthService.login("admin", "wrongpass"));
        assertFalse(AuthService.login("unknownuser", "admin123"));
        assertFalse(AuthService.isAuthenticated());
        assertNull(AuthService.getCurrentUser());
        assertThrows(SecurityException.class, AuthService::requireAuthenticated);
    }

    @Test
    void allThreeDemoRolesAuthenticateWithExpectedProfiles() throws SQLException {
        // Admin
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        assertEquals(Role.ADMIN, AuthService.getCurrentRole());
        AuthService.logout();

        // Technician linked to technician record
        assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));
        assertEquals(Role.TECHNICIAN, AuthService.getCurrentRole());
        assertNotNull(AuthService.getCurrentUser().getTechnicianId());
        AuthService.logout();

        // Student
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        assertEquals(Role.STUDENT, AuthService.getCurrentRole());
        AuthService.logout();
    }

    @Test
    void disabledAccountCannotLogIn() throws SQLException {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        UserService userService = new UserService();
        User created = userService.createUser(
                "Inactive Student", "inactive_stu", "pass1234",
                Role.STUDENT, User.STATUS_DISABLED, null
        );
        assertEquals(User.STATUS_DISABLED, created.getStatus());
        AuthService.logout();

        assertThrows(IllegalArgumentException.class,
                () -> AuthService.login("inactive_stu", "pass1234"));
        assertFalse(AuthService.isAuthenticated());
    }

    @Test
    void logoutClearsSessionAndReloginWorks() throws SQLException {
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        assertTrue(AuthService.isAuthenticated());

        AuthService.logout();
        assertFalse(AuthService.isAuthenticated());
        assertNull(AuthService.getCurrentUser());

        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        assertEquals(Role.STUDENT, AuthService.getCurrentRole());
    }
}
