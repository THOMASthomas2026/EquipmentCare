package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Equipment;
import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.Technician;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.TechnicianService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller for managing maintenance requests, technician assignment, and repair logs.
 */
public class MaintenanceController {

    @FXML private ComboBox<String> statusFilterCombo;

    @FXML private TableView<MaintenanceRequest> requestsTable;
    @FXML private TableColumn<MaintenanceRequest, Number> idCol;
    @FXML private TableColumn<MaintenanceRequest, String> equipmentCol;
    @FXML private TableColumn<MaintenanceRequest, String> problemCol;
    @FXML private TableColumn<MaintenanceRequest, String> priorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> dateCol;
    @FXML private TableColumn<MaintenanceRequest, String> submittedByCol;
    @FXML private TableColumn<MaintenanceRequest, String> technicianCol;
    @FXML private TableColumn<MaintenanceRequest, String> statusCol;

    @FXML private TableView<MaintenanceRecord> recordsTable;
    @FXML private TableColumn<MaintenanceRecord, Number> recIdCol;
    @FXML private TableColumn<MaintenanceRecord, String> recTechnicianCol;
    @FXML private TableColumn<MaintenanceRecord, String> recActionCol;
    @FXML private TableColumn<MaintenanceRecord, LocalDate> recDateCol;
    @FXML private TableColumn<MaintenanceRecord, Number> recCostCol;

    @FXML private ComboBox<Equipment> equipmentCombo;
    @FXML private TextArea problemArea;
    @FXML private ComboBox<String> priorityCombo;
    @FXML private DatePicker requestDatePicker;
    @FXML private ComboBox<Technician> technicianCombo;
    @FXML private ComboBox<String> statusCombo;
    @FXML private TextField actionTakenField;
    @FXML private TextField repairCostField;

    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final EquipmentService equipmentService = new EquipmentService();
    private final TechnicianService technicianService = new TechnicianService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();
        configureTables();
        configureCombos();

        requestsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
            if (selected != null) {
                populateForm(selected);
                loadRecordsForRequest(selected.getId());
            } else {
                recordsTable.getItems().clear();
            }
        });

        statusFilterCombo.setOnAction(event -> loadRequests());

        technicianCombo.setOnAction(event -> {
            if (technicianCombo.getValue() != null && "Pending".equals(statusCombo.getValue())) {
                statusCombo.setValue("Assigned");
            }
        });

        loadDropdownData();
        loadRequests();
        setDefaults();
    }

    @FXML
    public void handleRefresh() {
        loadDropdownData();
        loadRequests();
    }

    @FXML
    public void handleCreate() {
        try {
            MaintenanceRequest request = buildRequestFromForm(0);
            maintenanceService.createRequest(request);
            saveOptionalRepairRecord(request);
            loadRequests();
            handleClear();
            MainApp.showInfo("Request Created", "Maintenance request #" + request.getId() + " has been created.");
        } catch (IllegalArgumentException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not create maintenance request.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleUpdate() {
        MaintenanceRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Selection", "Please select a maintenance request from the table to update.");
            return;
        }

        try {
            MaintenanceRequest updated = buildRequestFromForm(selected.getId());
            maintenanceService.updateRequest(updated);
            saveOptionalRepairRecord(updated);
            loadRequests();
            loadRecordsForRequest(updated.getId());
            MainApp.showInfo("Request Updated", "Maintenance request #" + updated.getId() + " has been updated.");
        } catch (IllegalArgumentException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not update maintenance request.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleDelete() {
        MaintenanceRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Selection", "Please select a maintenance request from the table to delete.");
            return;
        }

        if (!MainApp.showConfirmation("Confirm Deletion",
                "Delete maintenance request #" + selected.getId() + " for '" + selected.getEquipmentName() + "'?")) {
            return;
        }

        try {
            maintenanceService.deleteRequest(selected.getId());
            loadRequests();
            handleClear();
        } catch (IllegalArgumentException e) {
            MainApp.showError("Validation Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not delete maintenance request.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleClear() {
        requestsTable.getSelectionModel().clearSelection();
        recordsTable.getItems().clear();
        equipmentCombo.setValue(null);
        problemArea.clear();
        technicianCombo.setValue(null);
        actionTakenField.clear();
        repairCostField.clear();
        setDefaults();
    }

    private void configureTables() {
        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        equipmentCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        problemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        priorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        dateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        submittedByCol.setCellValueFactory(cell -> cell.getValue().submittedByNameProperty());
        technicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        statusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());

        requestsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        requestsTable.setPlaceholder(new Label("No maintenance requests found."));

        recIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        recTechnicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        recActionCol.setCellValueFactory(cell -> cell.getValue().actionTakenProperty());
        recDateCol.setCellValueFactory(cell -> cell.getValue().completionDateProperty());
        recCostCol.setCellValueFactory(cell -> cell.getValue().costProperty());

        recordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        recordsTable.setPlaceholder(new Label("Select a request to view its repair records."));
    }

    private void configureCombos() {
        statusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Pending", "Assigned", "In Progress", "Resolved"
        ));
        statusFilterCombo.setValue("All");

        priorityCombo.setItems(FXCollections.observableArrayList("Low", "Medium", "High", "Critical"));
        statusCombo.setItems(FXCollections.observableArrayList("Pending", "Assigned", "In Progress", "Resolved"));

        equipmentCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Equipment eq) {
                return eq == null ? "" : eq.getName() + " (" + eq.getSerialNumber() + ")";
            }

            @Override
            public Equipment fromString(String string) {
                return null;
            }
        });

        technicianCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Technician tech) {
                return tech == null ? "Unassigned" : tech.getFullName() + " [" + tech.getAvailabilityStatus() + "]";
            }

            @Override
            public Technician fromString(String string) {
                return null;
            }
        });
    }

    private void loadDropdownData() {
        try {
            List<Equipment> equipmentList = equipmentService.getAllEquipment();
            equipmentCombo.setItems(FXCollections.observableArrayList(equipmentList));

            List<Technician> techOptions = new ArrayList<>();
            techOptions.add(null);
            techOptions.addAll(technicianService.getAllTechnicians());
            technicianCombo.setItems(FXCollections.observableArrayList(techOptions));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load equipment or technicians.\n\n" + e.getMessage());
        }
    }

    private void loadRequests() {
        try {
            String filter = statusFilterCombo.getValue();
            List<MaintenanceRequest> list = maintenanceService.getRequestsByStatus(filter);
            requestsTable.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load maintenance requests.\n\n" + e.getMessage());
        }
    }

    private void loadRecordsForRequest(int requestId) {
        try {
            List<MaintenanceRecord> records = maintenanceService.getRecordsForRequest(requestId);
            recordsTable.setItems(FXCollections.observableArrayList(records));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load repair records.\n\n" + e.getMessage());
        }
    }

    private void populateForm(MaintenanceRequest request) {
        equipmentCombo.getItems().stream()
                .filter(eq -> eq.getId() == request.getEquipmentId())
                .findFirst()
                .ifPresent(equipmentCombo::setValue);

        problemArea.setText(request.getProblemDescription());
        priorityCombo.setValue(request.getPriority());
        requestDatePicker.setValue(request.getRequestDate());

        if (request.getTechnicianId() == null) {
            technicianCombo.setValue(null);
        } else {
            technicianCombo.getItems().stream()
                    .filter(t -> t != null && t.getId() == request.getTechnicianId())
                    .findFirst()
                    .ifPresentOrElse(technicianCombo::setValue, () -> technicianCombo.setValue(null));
        }

        statusCombo.setValue(request.getStatus());
        actionTakenField.clear();
        repairCostField.clear();
    }

    private MaintenanceRequest buildRequestFromForm(int id) {
        Equipment selectedEquipment = equipmentCombo.getValue();
        int equipmentId = selectedEquipment != null ? selectedEquipment.getId() : 0;
        Technician selectedTech = technicianCombo.getValue();
        Integer techId = selectedTech != null ? selectedTech.getId() : null;

        return new MaintenanceRequest(
                id,
                equipmentId,
                selectedEquipment != null ? selectedEquipment.getName() : "",
                problemArea.getText(),
                priorityCombo.getValue(),
                requestDatePicker.getValue(),
                techId,
                selectedTech != null ? selectedTech.getFullName() : "Unassigned",
                statusCombo.getValue()
        );
    }

    private void saveOptionalRepairRecord(MaintenanceRequest request) throws SQLException {
        String actionTaken = actionTakenField.getText();
        if (actionTaken == null || actionTaken.isBlank()) {
            return;
        }
        double cost = parseCost(repairCostField.getText());
        MaintenanceRecord record = new MaintenanceRecord(
                request.getId(),
                request.getTechnicianId(),
                actionTaken,
                LocalDate.now(),
                cost
        );
        maintenanceService.addRepairRecord(record);
    }

    private double parseCost(String costText) {
        if (costText == null || costText.isBlank()) {
            return 0.0;
        }
        try {
            double cost = Double.parseDouble(costText.trim());
            if (cost < 0) {
                throw new IllegalArgumentException("Repair cost cannot be negative.");
            }
            return cost;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid numeric repair cost (e.g., 25.50).");
        }
    }

    private void setDefaults() {
        priorityCombo.setValue("Medium");
        requestDatePicker.setValue(LocalDate.now());
        statusCombo.setValue("Pending");
    }
}
