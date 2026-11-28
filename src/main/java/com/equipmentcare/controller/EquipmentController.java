package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Equipment;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for managing equipment inventory (CRUD and search).
 */
public class EquipmentController {

    @FXML private TextField searchField;

    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Number> idCol;
    @FXML private TableColumn<Equipment, String> nameCol;
    @FXML private TableColumn<Equipment, String> categoryCol;
    @FXML private TableColumn<Equipment, String> serialCol;
    @FXML private TableColumn<Equipment, String> locationCol;
    @FXML private TableColumn<Equipment, LocalDate> purchaseDateCol;
    @FXML private TableColumn<Equipment, String> conditionCol;
    @FXML private TableColumn<Equipment, String> statusCol;

    @FXML private TextField nameField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextField serialNumberField;
    @FXML private TextField locationField;
    @FXML private DatePicker purchaseDatePicker;
    @FXML private ComboBox<String> conditionCombo;
    @FXML private ComboBox<String> statusCombo;

    private final EquipmentService equipmentService = new EquipmentService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        nameCol.setCellValueFactory(cell -> cell.getValue().nameProperty());
        categoryCol.setCellValueFactory(cell -> cell.getValue().categoryProperty());
        serialCol.setCellValueFactory(cell -> cell.getValue().serialNumberProperty());
        locationCol.setCellValueFactory(cell -> cell.getValue().locationProperty());
        purchaseDateCol.setCellValueFactory(cell -> cell.getValue().purchaseDateProperty());
        conditionCol.setCellValueFactory(cell -> cell.getValue().conditionProperty());
        statusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());

        equipmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        equipmentTable.setPlaceholder(new Label("No equipment records found."));

        categoryCombo.setItems(FXCollections.observableArrayList(
                "IT & Computing",
                "Laboratory",
                "Medical",
                "Audio / Visual",
                "HVAC & Facilities",
                "Workshop / Tools",
                "Office Equipment"
        ));
        conditionCombo.setItems(FXCollections.observableArrayList("Excellent", "Good", "Fair", "Poor"));
        statusCombo.setItems(FXCollections.observableArrayList(
                "Operational", "Under Maintenance", "Out of Service", "Retired"
        ));

        setDefaultComboValues();

        equipmentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            if (selected != null) {
                populateForm(selected);
            }
        });

        searchField.setOnAction(event -> handleSearch());
        loadEquipment();
    }

    @FXML
    public void handleSearch() {
        try {
            List<Equipment> results = equipmentService.searchEquipment(searchField.getText());
            equipmentTable.setItems(FXCollections.observableArrayList(results));
        } catch (SQLException e) {
            MainApp.showError("Search Error", "Could not search equipment records.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleClearSearch() {
        searchField.clear();
        loadEquipment();
    }

    @FXML
    public void handleAdd() {
        try {
            Equipment equipment = buildEquipmentFromForm(0);
            equipmentService.addEquipment(equipment);
            loadEquipment();
            handleClear();
            MainApp.showInfo("Equipment Added", "Equipment '" + equipment.getName() + "' has been registered.");
        } catch (IllegalArgumentException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not save equipment.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleUpdate() {
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Selection", "Please select an equipment item from the table to update.");
            return;
        }

        try {
            Equipment updated = buildEquipmentFromForm(selected.getId());
            equipmentService.updateEquipment(updated);
            loadEquipment();
            handleClear();
            MainApp.showInfo("Equipment Updated", "Equipment '" + updated.getName() + "' has been updated.");
        } catch (IllegalArgumentException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not update equipment.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleDelete() {
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Selection", "Please select an equipment item from the table to delete.");
            return;
        }

        try {
            int linkedCount = equipmentService.getLinkedRequestCount(selected.getId());
            String message = "Are you sure you want to delete '" + selected.getName()
                    + "' (Serial: " + selected.getSerialNumber() + ")?";
            if (linkedCount > 0) {
                message += "\n\nWarning: This will also delete " + linkedCount
                        + " linked maintenance request(s).";
            }

            if (!MainApp.showConfirmation("Confirm Deletion", message)) {
                return;
            }

            equipmentService.deleteEquipment(selected.getId());
            loadEquipment();
            handleClear();
        } catch (IllegalArgumentException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not delete equipment.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleClear() {
        equipmentTable.getSelectionModel().clearSelection();
        nameField.clear();
        categoryCombo.setValue(null);
        categoryCombo.getEditor().clear();
        serialNumberField.clear();
        locationField.clear();
        purchaseDatePicker.setValue(null);
        setDefaultComboValues();
    }

    private void loadEquipment() {
        try {
            List<Equipment> list = equipmentService.getAllEquipment();
            equipmentTable.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load equipment list.\n\n" + e.getMessage());
        }
    }

    private void populateForm(Equipment equipment) {
        nameField.setText(equipment.getName());
        categoryCombo.setValue(equipment.getCategory());
        categoryCombo.getEditor().setText(equipment.getCategory());
        serialNumberField.setText(equipment.getSerialNumber());
        locationField.setText(equipment.getLocation());
        purchaseDatePicker.setValue(equipment.getPurchaseDate());
        conditionCombo.setValue(equipment.getCondition());
        statusCombo.setValue(equipment.getStatus());
    }

    private Equipment buildEquipmentFromForm(int id) {
        String category = categoryCombo.getEditor().getText();
        if (category == null || category.isBlank()) {
            category = categoryCombo.getValue();
        }

        return new Equipment(
                id,
                nameField.getText(),
                category,
                serialNumberField.getText(),
                locationField.getText(),
                purchaseDatePicker.getValue(),
                conditionCombo.getValue(),
                statusCombo.getValue()
        );
    }

    private void setDefaultComboValues() {
        conditionCombo.setValue("Good");
        statusCombo.setValue("Operational");
    }
}
