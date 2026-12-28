package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Technician;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.util.AvatarAssets;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.util.List;

/**
 * Controller for registering, editing, and managing technicians.
 */
public class TechnicianController {

    @FXML private TableView<Technician> techniciansTable;
    @FXML private TableColumn<Technician, Technician> avatarCol;
    @FXML private TableColumn<Technician, Number> idCol;
    @FXML private TableColumn<Technician, String> nameCol;
    @FXML private TableColumn<Technician, String> specializationCol;
    @FXML private TableColumn<Technician, String> phoneCol;
    @FXML private TableColumn<Technician, String> availabilityCol;

    @FXML private TextField fullNameField;
    @FXML private TextField specializationField;
    @FXML private TextField phoneField;
    @FXML private ComboBox<String> availabilityCombo;

    private final TechnicianService technicianService = new TechnicianService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        avatarCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue()));
        avatarCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Technician item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : AvatarAssets.createAvatar(item.getFullName(), 28));
            }
        });
        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        nameCol.setCellValueFactory(cell -> cell.getValue().fullNameProperty());
        specializationCol.setCellValueFactory(cell -> cell.getValue().specializationProperty());
        phoneCol.setCellValueFactory(cell -> cell.getValue().phoneNumberProperty());
        availabilityCol.setCellValueFactory(cell -> cell.getValue().availabilityStatusProperty());

        techniciansTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        techniciansTable.setPlaceholder(new Label("No technicians registered yet."));

        availabilityCombo.setItems(FXCollections.observableArrayList("Available", "Busy", "On Leave"));
        availabilityCombo.setValue("Available");

        techniciansTable.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            if (selected != null) {
                populateForm(selected);
            }
        });

        loadTechnicians();
    }

    @FXML
    public void handleRefresh() {
        loadTechnicians();
    }

    @FXML
    public void handleAdd() {
        try {
            Technician technician = buildTechnicianFromForm(0);
            technicianService.addTechnician(technician);
            loadTechnicians();
            handleClear();
            MainApp.showInfo("Technician Added", "Technician '" + technician.getFullName() + "' has been registered.");
        } catch (IllegalArgumentException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not save technician.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleUpdate() {
        Technician selected = techniciansTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Selection", "Please select a technician from the table to update.");
            return;
        }

        try {
            Technician updated = buildTechnicianFromForm(selected.getId());
            technicianService.updateTechnician(updated);
            loadTechnicians();
            handleClear();
            MainApp.showInfo("Technician Updated", "Technician '" + updated.getFullName() + "' has been updated.");
        } catch (IllegalArgumentException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not update technician.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleDelete() {
        Technician selected = techniciansTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Selection", "Please select a technician from the table to delete.");
            return;
        }

        if (!MainApp.showConfirmation("Confirm Deletion",
                "Are you sure you want to remove technician '" + selected.getFullName() + "'?")) {
            return;
        }

        try {
            technicianService.deleteTechnician(selected.getId());
            loadTechnicians();
            handleClear();
        } catch (IllegalArgumentException e) {
            MainApp.showError("Cannot Delete Technician", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not delete technician.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleClear() {
        techniciansTable.getSelectionModel().clearSelection();
        fullNameField.clear();
        specializationField.clear();
        phoneField.clear();
        availabilityCombo.setValue("Available");
    }

    private void loadTechnicians() {
        try {
            List<Technician> list = technicianService.getAllTechnicians();
            techniciansTable.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load technicians.\n\n" + e.getMessage());
        }
    }

    private void populateForm(Technician technician) {
        fullNameField.setText(technician.getFullName());
        specializationField.setText(technician.getSpecialization());
        phoneField.setText(technician.getPhoneNumber());
        availabilityCombo.setValue(technician.getAvailabilityStatus());
    }

    private Technician buildTechnicianFromForm(int id) {
        return new Technician(
                id,
                fullNameField.getText(),
                specializationField.getText(),
                phoneField.getText(),
                availabilityCombo.getValue()
        );
    }
}
