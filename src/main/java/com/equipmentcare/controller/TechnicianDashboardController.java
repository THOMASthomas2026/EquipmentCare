package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Equipment;
import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.Technician;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.TechnicianService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Role-specific workspace controller for TECHNICIAN users.
 * Strictly scopes tasks and repair logs to the authenticated technician's linked profile.
 */
public class TechnicianDashboardController {

    @FXML private StackPane sidebarLogoContainer;
    @FXML private Button navOverviewBtn;
    @FXML private Button navTasksBtn;
    @FXML private Button navEquipmentBtn;
    @FXML private Button navHistoryBtn;
    @FXML private Label signedInUserLabel;
    @FXML private Label specializationLabel;

    @FXML private VBox overviewPane;
    @FXML private VBox tasksPane;
    @FXML private VBox equipmentPane;
    @FXML private VBox historyPane;

    @FXML private Label assignedCountLabel;
    @FXML private Label inProgressCountLabel;
    @FXML private Label resolvedCountLabel;

    @FXML private TableView<MaintenanceRequest> overviewTasksTable;
    @FXML private TableColumn<MaintenanceRequest, Number> ovIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovProblemCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> ovDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovStatusCol;

    @FXML private ComboBox<String> taskStatusFilterCombo;
    @FXML private TableView<MaintenanceRequest> assignedTasksTable;
    @FXML private TableColumn<MaintenanceRequest, Number> taskIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> taskEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> taskProblemCol;
    @FXML private TableColumn<MaintenanceRequest, String> taskPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> taskDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> taskStatusCol;

    @FXML private Label selectedTaskEquipLabel;
    @FXML private Label selectedTaskProblemLabel;
    @FXML private ComboBox<String> taskUpdateStatusCombo;
    @FXML private TextArea repairNotesArea;
    @FXML private TextField repairCostField;

    @FXML private TextField equipmentSearchField;
    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Number> eqIdCol;
    @FXML private TableColumn<Equipment, String> eqNameCol;
    @FXML private TableColumn<Equipment, String> eqCategoryCol;
    @FXML private TableColumn<Equipment, String> eqSerialCol;
    @FXML private TableColumn<Equipment, String> eqLocationCol;
    @FXML private TableColumn<Equipment, String> eqConditionCol;
    @FXML private TableColumn<Equipment, String> eqStatusCol;
    @FXML private Label eqDetailLabel;

    @FXML private TableView<MaintenanceRecord> historyTable;
    @FXML private TableColumn<MaintenanceRecord, Number> histIdCol;
    @FXML private TableColumn<MaintenanceRecord, Number> histReqIdCol;
    @FXML private TableColumn<MaintenanceRecord, String> histEquipCol;
    @FXML private TableColumn<MaintenanceRecord, String> histActionCol;
    @FXML private TableColumn<MaintenanceRecord, LocalDate> histDateCol;
    @FXML private TableColumn<MaintenanceRecord, Number> histCostCol;

    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final EquipmentService equipmentService = new EquipmentService();
    private final TechnicianService technicianService = new TechnicianService();

    @FXML
    public void initialize() {
        User techUser = AccessControlService.requireTechnicianWithProfile();

        if (sidebarLogoContainer != null) {
            sidebarLogoContainer.getChildren().setAll(MainApp.createBrandLogo(38));
        }
        signedInUserLabel.setText(techUser.getFullName());

        try {
            Technician profile = technicianService.getMyTechnicianProfile();
            if (profile != null) {
                specializationLabel.setText(profile.getSpecialization() + " (" + profile.getAvailabilityStatus() + ")");
            }
        } catch (SQLException e) {
            specializationLabel.setText("Technician Profile #" + techUser.getTechnicianId());
        }

        configureTables();

        taskStatusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Assigned", "In Progress", "Resolved"
        ));
        taskStatusFilterCombo.setValue("All");
        taskStatusFilterCombo.setOnAction(event -> loadAssignedTasks());

        taskUpdateStatusCombo.setItems(FXCollections.observableArrayList(
                "Assigned", "In Progress", "Resolved"
        ));

        assignedTasksTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                selectedTaskEquipLabel.setText(selected.getEquipmentName() + " (Req #" + selected.getId() + ")");
                selectedTaskProblemLabel.setText(selected.getProblemDescription());
                taskUpdateStatusCombo.setValue(selected.getStatus());
            } else {
                selectedTaskEquipLabel.setText("Select a task from the table");
                selectedTaskProblemLabel.setText("-");
                taskUpdateStatusCombo.setValue(null);
            }
        });

        equipmentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                eqDetailLabel.setText(
                        "ID: " + selected.getId()
                                + "\nName: " + selected.getName()
                                + "\nCategory: " + selected.getCategory()
                                + "\nSerial No.: " + selected.getSerialNumber()
                                + "\nLocation: " + selected.getLocation()
                                + "\nPurchase Date: " + (selected.getPurchaseDate() != null ? selected.getPurchaseDate() : "N/A")
                                + "\nCondition: " + selected.getCondition()
                                + "\nStatus: " + selected.getStatus()
                );
            }
        });

        equipmentSearchField.setOnAction(event -> handleEquipmentSearch());

        showOverview();
        refreshAll();
    }

    @FXML
    public void showOverview() {
        AccessControlService.requireTechnicianWithProfile();
        switchPane(overviewPane, navOverviewBtn);
        refreshAll();
    }

    @FXML
    public void showTasks() {
        AccessControlService.requireTechnicianWithProfile();
        switchPane(tasksPane, navTasksBtn);
        loadAssignedTasks();
    }

    @FXML
    public void showEquipment() {
        AccessControlService.requireTechnicianWithProfile();
        switchPane(equipmentPane, navEquipmentBtn);
        loadEquipment(null);
    }

    @FXML
    public void showHistory() {
        AccessControlService.requireTechnicianWithProfile();
        switchPane(historyPane, navHistoryBtn);
        loadHistory();
    }

    @FXML
    public void refreshAll() {
        AccessControlService.requireTechnicianWithProfile();
        loadOverview();
        loadAssignedTasks();
        loadEquipment(equipmentSearchField.getText());
        loadHistory();
    }

    @FXML
    public void handleSaveTaskProgress() {
        AccessControlService.requireTechnicianWithProfile();
        MaintenanceRequest selected = assignedTasksTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MainApp.showError("No Task Selected", "Please select one of your assigned maintenance tasks.");
            return;
        }

        String newStatus = taskUpdateStatusCombo.getValue();
        if (newStatus == null || newStatus.isBlank()) {
            MainApp.showError("Validation Error", "Please choose a status (Assigned, In Progress, or Resolved).");
            return;
        }

        try {
            String notes = repairNotesArea.getText();
            double cost = parseCost(repairCostField.getText());

            maintenanceService.updateMyAssignedRequestStatus(selected.getId(), newStatus);

            if (notes != null && !notes.isBlank()) {
                MaintenanceRecord record = new MaintenanceRecord(
                        selected.getId(),
                        null,
                        notes.trim(),
                        LocalDate.now(),
                        cost
                );
                maintenanceService.addRepairRecord(record);
            }

            repairNotesArea.clear();
            repairCostField.clear();
            refreshAll();
            MainApp.showInfo("Task Updated", "Maintenance request #" + selected.getId() + " updated to " + newStatus + ".");
        } catch (IllegalArgumentException | SecurityException e) {
            MainApp.showError("Action Failed", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not update assigned task.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleEquipmentSearch() {
        AccessControlService.requireTechnicianWithProfile();
        loadEquipment(equipmentSearchField.getText());
    }

    @FXML
    public void handleClearEquipmentSearch() {
        AccessControlService.requireTechnicianWithProfile();
        equipmentSearchField.clear();
        loadEquipment(null);
    }

    @FXML
    public void handleLogout() {
        if (MainApp.showConfirmation("Confirm Logout", "Are you sure you want to log out of SIT EquipmentCare?")) {
            MainApp.logout();
        }
    }

    private void configureTables() {
        ovIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        ovEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        ovProblemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        ovPriorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        ovDateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        ovStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        overviewTasksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        overviewTasksTable.setPlaceholder(new Label("No maintenance tasks currently assigned to you."));

        taskIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        taskEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        taskProblemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        taskPriorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        taskDateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        taskStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        assignedTasksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        assignedTasksTable.setPlaceholder(new Label("No assigned tasks match this filter."));

        eqIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        eqNameCol.setCellValueFactory(cell -> cell.getValue().nameProperty());
        eqCategoryCol.setCellValueFactory(cell -> cell.getValue().categoryProperty());
        eqSerialCol.setCellValueFactory(cell -> cell.getValue().serialNumberProperty());
        eqLocationCol.setCellValueFactory(cell -> cell.getValue().locationProperty());
        eqConditionCol.setCellValueFactory(cell -> cell.getValue().conditionProperty());
        eqStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        equipmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        equipmentTable.setPlaceholder(new Label("No equipment found."));

        histIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        histReqIdCol.setCellValueFactory(cell -> cell.getValue().requestIdProperty());
        histEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        histActionCol.setCellValueFactory(cell -> cell.getValue().actionTakenProperty());
        histDateCol.setCellValueFactory(cell -> cell.getValue().completionDateProperty());
        histCostCol.setCellValueFactory(cell -> cell.getValue().costProperty());
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyTable.setPlaceholder(new Label("No completed repair logs yet."));
    }

    private void loadOverview() {
        try {
            List<MaintenanceRequest> allMine = maintenanceService.getRequestsForCurrentUser("All");
            long assigned = allMine.stream().filter(r -> "Assigned".equals(r.getStatus())).count();
            long inProgress = allMine.stream().filter(r -> "In Progress".equals(r.getStatus())).count();
            long resolved = allMine.stream().filter(r -> "Resolved".equals(r.getStatus())).count();

            assignedCountLabel.setText(String.valueOf(assigned));
            inProgressCountLabel.setText(String.valueOf(inProgress));
            resolvedCountLabel.setText(String.valueOf(resolved));

            List<MaintenanceRequest> recent = allMine.size() > 10 ? allMine.subList(0, 10) : allMine;
            overviewTasksTable.setItems(FXCollections.observableArrayList(recent));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load technician overview.\n\n" + e.getMessage());
        }
    }

    private void loadAssignedTasks() {
        try {
            List<MaintenanceRequest> tasks = maintenanceService.getRequestsForCurrentUser(taskStatusFilterCombo.getValue());
            assignedTasksTable.setItems(FXCollections.observableArrayList(tasks));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load assigned tasks.\n\n" + e.getMessage());
        }
    }

    private void loadEquipment(String query) {
        try {
            List<Equipment> list = equipmentService.searchEquipment(query);
            equipmentTable.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load equipment details.\n\n" + e.getMessage());
        }
    }

    private void loadHistory() {
        try {
            List<MaintenanceRecord> records = maintenanceService.getMyRepairRecords();
            historyTable.setItems(FXCollections.observableArrayList(records));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load repair history.\n\n" + e.getMessage());
        }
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
            throw new IllegalArgumentException("Please enter a valid numeric repair cost (e.g., 20.00).");
        }
    }

    private void switchPane(VBox targetPane, Button activeButton) {
        for (VBox pane : List.of(overviewPane, tasksPane, equipmentPane, historyPane)) {
            boolean show = pane == targetPane;
            pane.setVisible(show);
            pane.setManaged(show);
        }
        for (Button btn : List.of(navOverviewBtn, navTasksBtn, navEquipmentBtn, navHistoryBtn)) {
            btn.getStyleClass().remove("nav-button-active");
        }
        if (!activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }
}
