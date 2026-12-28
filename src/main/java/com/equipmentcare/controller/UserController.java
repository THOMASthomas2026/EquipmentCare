package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.Technician;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.service.UserService;
import com.equipmentcare.util.AvatarAssets;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Administrator controller for managing user accounts, roles, and active/disabled states.
 */
public class UserController {

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, User> avatarCol;
    @FXML private TableColumn<User, Number> idCol;
    @FXML private TableColumn<User, String> fullNameCol;
    @FXML private TableColumn<User, String> usernameCol;
    @FXML private TableColumn<User, String> roleCol;
    @FXML private TableColumn<User, String> technicianCol;
    @FXML private TableColumn<User, String> statusCol;

    @FXML private TextField fullNameField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<Role> roleCombo;
    @FXML private ComboBox<Technician> technicianCombo;
    @FXML private ComboBox<String> statusCombo;

    private final UserService userService = new UserService();
    private final TechnicianService technicianService = new TechnicianService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();

        avatarCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue()));
        avatarCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : AvatarAssets.createAvatar(item.getFullName(), 28));
            }
        });
        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        fullNameCol.setCellValueFactory(cell -> cell.getValue().fullNameProperty());
        usernameCol.setCellValueFactory(cell -> cell.getValue().usernameProperty());
        roleCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getRole().name()));
        technicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        statusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());

        usersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        usersTable.setPlaceholder(new Label("No user accounts found."));

        roleCombo.setItems(FXCollections.observableArrayList(Role.ADMIN, Role.TECHNICIAN, Role.STUDENT));
        roleCombo.setValue(Role.STUDENT);
        statusCombo.setItems(FXCollections.observableArrayList(User.STATUS_ACTIVE, User.STATUS_DISABLED));
        statusCombo.setValue(User.STATUS_ACTIVE);

        technicianCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Technician tech) {
                return tech == null ? "None" : tech.getFullName() + " (" + tech.getSpecialization() + ")";
            }

            @Override
            public Technician fromString(String s) {
                return null;
            }
        });

        roleCombo.setOnAction(event -> updateTechnicianComboAvailability());
        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                populateForm(selected);
            }
        });

        loadTechnicians();
        loadUsers();
        updateTechnicianComboAvailability();
    }

    @FXML
    public void handleRefresh() {
        AccessControlService.requireAdmin();
        loadTechnicians();
        loadUsers();
    }

    @FXML
    public void handleAdd() {
        AccessControlService.requireAdmin();
        try {
            Role role = roleCombo.getValue();
            Technician linked = role == Role.TECHNICIAN ? technicianCombo.getValue() : null;
            Integer techId = linked != null ? linked.getId() : null;

            User created = userService.createUser(
                    fullNameField.getText(),
                    usernameField.getText(),
                    passwordField.getText(),
                    role,
                    statusCombo.getValue(),
                    techId
            );
            loadUsers();
            handleClear();
            MainApp.showInfo("User Created", "Account '" + created.getUsername() + "' created with role " + created.getRole() + ".");
        } catch (IllegalArgumentException | SecurityException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not create user account.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleUpdate() {
        AccessControlService.requireAdmin();
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Selection", "Please select a user account from the table to update.");
            return;
        }

        try {
            Role role = roleCombo.getValue();
            Technician linked = role == Role.TECHNICIAN ? technicianCombo.getValue() : null;
            Integer techId = linked != null ? linked.getId() : null;

            userService.updateUser(
                    selected.getId(),
                    fullNameField.getText(),
                    usernameField.getText(),
                    passwordField.getText(),
                    role,
                    statusCombo.getValue(),
                    techId
            );
            loadUsers();
            handleClear();
            MainApp.showInfo("User Updated", "User account has been updated.");
        } catch (IllegalArgumentException | SecurityException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not update user account.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleToggleStatus() {
        AccessControlService.requireAdmin();
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Selection", "Please select a user account to enable or disable.");
            return;
        }

        String nextStatus = selected.isActive() ? User.STATUS_DISABLED : User.STATUS_ACTIVE;
        String actionLabel = selected.isActive() ? "disable" : "enable";
        if (!MainApp.showConfirmation("Confirm Status Change",
                "Are you sure you want to " + actionLabel + " account '" + selected.getUsername() + "'?")) {
            return;
        }

        try {
            userService.setAccountStatus(selected.getId(), nextStatus);
            loadUsers();
            handleClear();
        } catch (IllegalArgumentException | SecurityException e) {
            MainApp.showError("Action Blocked", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not update account status.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleClear() {
        usersTable.getSelectionModel().clearSelection();
        fullNameField.clear();
        usernameField.clear();
        passwordField.clear();
        roleCombo.setValue(Role.STUDENT);
        technicianCombo.setValue(null);
        statusCombo.setValue(User.STATUS_ACTIVE);
        updateTechnicianComboAvailability();
    }

    private void loadTechnicians() {
        try {
            List<Technician> options = new ArrayList<>();
            options.add(null);
            options.addAll(technicianService.getAllTechnicians());
            technicianCombo.setItems(FXCollections.observableArrayList(options));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load technicians.\n\n" + e.getMessage());
        }
    }

    private void loadUsers() {
        try {
            usersTable.setItems(FXCollections.observableArrayList(userService.getAllUsers()));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load user accounts.\n\n" + e.getMessage());
        }
    }

    private void populateForm(User user) {
        fullNameField.setText(user.getFullName());
        usernameField.setText(user.getUsername());
        passwordField.clear();
        roleCombo.setValue(user.getRole());
        statusCombo.setValue(user.getStatus());

        if (user.getTechnicianId() == null) {
            technicianCombo.setValue(null);
        } else {
            technicianCombo.getItems().stream()
                    .filter(t -> t != null && t.getId() == user.getTechnicianId())
                    .findFirst()
                    .ifPresentOrElse(technicianCombo::setValue, () -> technicianCombo.setValue(null));
        }
        updateTechnicianComboAvailability();
    }

    private void updateTechnicianComboAvailability() {
        boolean isTech = roleCombo.getValue() == Role.TECHNICIAN;
        technicianCombo.setDisable(!isTech);
        if (!isTech) {
            technicianCombo.setValue(null);
        }
    }
}
