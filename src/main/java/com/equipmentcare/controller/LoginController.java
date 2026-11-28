package com.equipmentcare.controller;

import java.sql.SQLException;

import com.equipmentcare.MainApp;
import com.equipmentcare.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;

/**
 * Controller for the EquipmentCare login screen.
 */
public class LoginController {

    @FXML private StackPane logoContainer;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private ToggleButton togglePasswordBtn;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    @FXML
    public void initialize() {
        logoContainer.getChildren().setAll(MainApp.createBrandLogo(84));

        // Keep masked PasswordField and unmasked TextField synchronized
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        setPasswordVisible(false);
        clearError();

        usernameField.textProperty().addListener((obs, oldVal, newVal) -> clearError());
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> clearError());

        usernameField.setOnAction(event ->
                (passwordField.isVisible() ? passwordField : visiblePasswordField).requestFocus());
        passwordField.setOnAction(event -> handleLogin());
        visiblePasswordField.setOnAction(event -> handleLogin());
    }

    @FXML
    public void handleTogglePassword() {
        setPasswordVisible(togglePasswordBtn.isSelected());
    }

    @FXML
    public void handleLogin() {
        clearError();
        String username = usernameField.getText();
        String password = passwordField.getText();

        try {
            if (AuthService.login(username, password)) {
                passwordField.clear();
                MainApp.showDashboard();
            } else {
                showError("Invalid username or password. Please check your credentials and try again.");
                passwordField.selectAll();
            }
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            showError("Database error. Please try again later.");
        }
    }

    private void setPasswordVisible(boolean visible) {
        visiblePasswordField.setVisible(visible);
        visiblePasswordField.setManaged(visible);
        passwordField.setVisible(!visible);
        passwordField.setManaged(!visible);
        togglePasswordBtn.setText(visible ? "Hide" : "Show");
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void clearError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}


