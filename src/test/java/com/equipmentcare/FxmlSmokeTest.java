package com.equipmentcare;

import com.equipmentcare.controller.DashboardController;
import com.equipmentcare.controller.LoginController;
import com.equipmentcare.controller.StudentDashboardController;
import com.equipmentcare.controller.TechnicianDashboardController;
import com.equipmentcare.database.Database;
import com.equipmentcare.service.AuthService;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URL;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FxmlSmokeTest {

    @TempDir
    Path tempDir;

    @BeforeAll
    static void initJavaFxToolkit() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS), "JavaFX toolkit failed to start");
    }

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("smoke-test.db"));
        Database.initialize();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void allRoleDashboardsAndAuthorizationGuardsWorkInJavaFx() throws Exception {
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                // 1. Login view + Show/Hide password + validation
                FXMLLoader loginLoader = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/login.fxml"));
                Parent loginRoot = loginLoader.load();
                LoginController loginController = loginLoader.getController();
                assertNotNull(loginController);

                Scene scene = new Scene(loginRoot, 1220, 760);
                URL cssUrl = getClass().getResource("/com/equipmentcare/styles/styles.css");
                assertNotNull(cssUrl);
                scene.getStylesheets().add(cssUrl.toExternalForm());

                TextField usernameField = (TextField) loginRoot.lookup("#usernameField");
                PasswordField passwordField = (PasswordField) loginRoot.lookup("#passwordField");
                TextField visiblePasswordField = (TextField) loginRoot.lookup("#visiblePasswordField");
                ToggleButton toggleBtn = (ToggleButton) loginRoot.lookup("#togglePasswordBtn");
                Label errorLabel = (Label) loginRoot.lookup("#errorLabel");

                loginController.handleLogin();
                assertTrue(errorLabel.isVisible());

                passwordField.setText("secret123");
                toggleBtn.setSelected(true);
                loginController.handleTogglePassword();
                assertTrue(visiblePasswordField.isVisible());
                assertEquals("secret123", visiblePasswordField.getText());
                toggleBtn.setSelected(false);
                loginController.handleTogglePassword();

                // 2. Unauthenticated dashboard load blocked
                assertThrows(Exception.class, () -> new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/dashboard.fxml")).load());

                // 3. Admin login + all Admin screens
                usernameField.setText(AuthService.DEMO_ADMIN_USERNAME);
                passwordField.setText(AuthService.DEMO_ADMIN_PASSWORD);
                loginController.handleLogin();
                assertTrue(AuthService.isAuthenticated());

                FXMLLoader adminLoader = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/dashboard.fxml"));
                Parent adminRoot = adminLoader.load();
                DashboardController adminController = adminLoader.getController();
                scene.setRoot(adminRoot);
                adminController.showEquipment();
                adminController.showMaintenance();
                adminController.showTechnicians();
                adminController.showUsers();
                adminController.showReports();
                adminController.showDashboard();
                AuthService.logout();

                // 4. Technician login + Technician workspace (Admin screen blocked)
                assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));
                assertThrows(Exception.class, () -> new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/dashboard.fxml")).load());
                FXMLLoader techLoader = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/technician_dashboard.fxml"));
                Parent techRoot = techLoader.load();
                TechnicianDashboardController techController = techLoader.getController();
                scene.setRoot(techRoot);
                techController.showTasks();
                techController.showEquipment();
                techController.showHistory();
                techController.showOverview();
                AuthService.logout();

                // 5. Student login + Student portal (Admin & Technician screens blocked)
                assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
                assertThrows(Exception.class, () -> new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/dashboard.fxml")).load());
                assertThrows(Exception.class, () -> new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/technician_dashboard.fxml")).load());
                FXMLLoader studentLoader = new FXMLLoader(
                        getClass().getResource("/com/equipmentcare/view/student_dashboard.fxml"));
                Parent studentRoot = studentLoader.load();
                StudentDashboardController studentController = studentLoader.getController();
                scene.setRoot(studentRoot);
                studentController.showEquipment();
                studentController.showSubmitRequest();
                studentController.showMyRequests();
                studentController.showOverview();

                AuthService.logout();
                assertFalse(AuthService.isAuthenticated());
            } catch (Throwable t) {
                errorRef.set(t);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(15, TimeUnit.SECONDS), "JavaFX FXMLLoader smoke test timed out");
        assertNull(errorRef.get(), () -> "FXML/UI error: " + errorRef.get());
    }
}
