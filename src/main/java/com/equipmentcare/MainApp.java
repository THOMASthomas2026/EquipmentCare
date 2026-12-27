package com.equipmentcare;

import com.equipmentcare.database.Database;
import com.equipmentcare.model.Role;
import com.equipmentcare.service.AuthService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Entry point and single-stage navigation coordinator for EquipmentCare.
 */
public class MainApp extends Application {

    private static Stage primaryStage;
    private static Scene mainScene;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;

        try {
            Database.initialize();
        } catch (SQLException e) {
            showError("Database Initialization Error",
                    "Could not initialize the SQLite database at:\n"
                            + Database.getDatabasePath().toAbsolutePath() + "\n\n" + e.getMessage());
            return;
        }

        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(660);
        showLogin();
        primaryStage.show();
    }

    /**
     * Displays the login screen on the primary application stage.
     */
    public static void showLogin() {
        setRoot("/com/equipmentcare/view/login.fxml",
                "SIT EquipmentCare - Sign In");
    }

    /**
     * Displays the role-appropriate dashboard only if a user session is authenticated.
     */
    public static void showDashboard() {
        if (!AuthService.isAuthenticated()) {
            showError("Access Denied", "Please sign in to access SIT EquipmentCare.");
            showLogin();
            return;
        }
        Role role = AuthService.getCurrentRole();
        switch (role) {
            case ADMIN -> setRoot("/com/equipmentcare/view/dashboard.fxml",
                    "SIT EquipmentCare - Administrator Dashboard");
            case TECHNICIAN -> setRoot("/com/equipmentcare/view/technician_dashboard.fxml",
                    "SIT EquipmentCare - Technician Workspace");
            case STUDENT -> setRoot("/com/equipmentcare/view/student_dashboard.fxml",
                    "SIT EquipmentCare - Student Maintenance Portal");
            default -> {
                showError("Access Denied", "Unsupported user role.");
                logout();
            }
        }
    }

    /**
     * Clears the active session and returns to the login screen without closing the app.
     */
    public static void logout() {
        AuthService.logout();
        showLogin();
    }

    private static void setRoot(String fxmlPath, String title) {
        if (primaryStage == null) {
            return;
        }
        try {
            URL fxmlUrl = MainApp.class.getResource(fxmlPath);
            if (fxmlUrl == null) {
                throw new IOException("Resource not found: " + fxmlPath);
            }
            Parent root = FXMLLoader.load(fxmlUrl);

            if (mainScene == null) {
                mainScene = new Scene(root, 1220, 760);
                URL cssUrl = MainApp.class.getResource("/com/equipmentcare/styles/styles.css");
                if (cssUrl != null) {
                    mainScene.getStylesheets().add(cssUrl.toExternalForm());
                }
                primaryStage.setScene(mainScene);
            } else {
                mainScene.setRoot(root);
            }
            primaryStage.setTitle(title);
        } catch (IOException e) {
            showError("Navigation Error",
                    "Failed to load view: " + fxmlPath + "\n\n" + e.getMessage());
        }
    }

    /**
     * Builds the vector EquipmentCare emblem (engineering shield, precision gear, and wrench).
     */
    public static Node createBrandLogo(double size) {
        Group emblem = new Group();

        // Outer engineering shield
        SVGPath shield = new SVGPath();
        shield.setContent("M 32 3 L 57 12 L 57 31 C 57 47 45 57 32 61 C 19 57 7 47 7 31 L 7 12 Z");
        shield.setFill(Color.web("#0F2744"));
        shield.setStroke(Color.web("#22D3EE"));
        shield.setStrokeWidth(2.4);

        // 8-tooth precision gear built from 4 crossed bars + ring
        Group gear = new Group();
        for (int angle : new int[]{0, 45, 90, 135}) {
            Rectangle toothBar = new Rectangle(29.0, 17.0, 6.0, 30.0);
            toothBar.setArcWidth(2.0);
            toothBar.setArcHeight(2.0);
            toothBar.setFill(Color.web("#06B6D4"));
            toothBar.setRotate(angle);
            gear.getChildren().add(toothBar);
        }
        Circle gearOuter = new Circle(32.0, 32.0, 11.5, Color.web("#38BDF8"));
        Circle gearInner = new Circle(32.0, 32.0, 6.2, Color.web("#0F2744"));
        gear.getChildren().addAll(gearOuter, gearInner);

        // Diagonal maintenance wrench
        Group wrench = new Group();
        Rectangle handle = new Rectangle(29.6, 23.0, 4.8, 21.0);
        handle.setArcWidth(2.4);
        handle.setArcHeight(2.4);
        handle.setFill(Color.WHITE);

        Circle wrenchHead = new Circle(32.0, 20.5, 6.0, Color.WHITE);
        Rectangle wrenchJaw = new Rectangle(30.1, 14.0, 3.8, 6.5);
        wrenchJaw.setFill(Color.web("#0F2744"));
        Circle wrenchEndCap = new Circle(32.0, 43.5, 3.2, Color.WHITE);

        wrench.getChildren().addAll(handle, wrenchHead, wrenchJaw, wrenchEndCap);
        wrench.setRotate(-42);

        emblem.getChildren().addAll(shield, gear, wrench);

        double scale = size / 64.0;
        emblem.getTransforms().add(new Scale(scale, scale, 0, 0));

        Group wrapper = new Group(emblem);
        return wrapper;
    }

    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static boolean showConfirmation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
