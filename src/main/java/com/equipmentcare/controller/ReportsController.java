package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.Role;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.UserService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Administrator controller for operational reports and full repair history.
 */
public class ReportsController {

    @FXML private Label equipmentTotalLabel;
    @FXML private Label equipmentBreakdownLabel;
    @FXML private Label requestsTotalLabel;
    @FXML private Label requestsBreakdownLabel;
    @FXML private Label urgentRequestsLabel;
    @FXML private Label userAccountsSummaryLabel;
    @FXML private Label totalCostLabel;
    @FXML private Label repairRecordsCountLabel;

    @FXML private TableView<MaintenanceRecord> recordsTable;
    @FXML private TableColumn<MaintenanceRecord, Number> idCol;
    @FXML private TableColumn<MaintenanceRecord, Number> requestIdCol;
    @FXML private TableColumn<MaintenanceRecord, String> equipmentCol;
    @FXML private TableColumn<MaintenanceRecord, String> technicianCol;
    @FXML private TableColumn<MaintenanceRecord, String> actionCol;
    @FXML private TableColumn<MaintenanceRecord, LocalDate> dateCol;
    @FXML private TableColumn<MaintenanceRecord, Number> costCol;

    private final EquipmentService equipmentService = new EquipmentService();
    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final UserService userService = new UserService();

    @FXML
    public void initialize() {
        AccessControlService.requireAdmin();

        idCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        requestIdCol.setCellValueFactory(cell -> cell.getValue().requestIdProperty());
        equipmentCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        technicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        actionCol.setCellValueFactory(cell -> cell.getValue().actionTakenProperty());
        dateCol.setCellValueFactory(cell -> cell.getValue().completionDateProperty());
        costCol.setCellValueFactory(cell -> cell.getValue().costProperty());

        recordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        recordsTable.setPlaceholder(new Label("No repair records logged yet."));

        handleRefresh();
    }

    @FXML
    public void handleRefresh() {
        AccessControlService.requireAdmin();
        try {
            int totalEq = equipmentService.getTotalEquipmentCount();
            int operationalEq = equipmentService.getEquipmentCountByStatus("Operational");
            int underMaintEq = equipmentService.getEquipmentCountByStatus("Under Maintenance");

            int totalReq = maintenanceService.getTotalRequestCount();
            int resolvedReq = maintenanceService.getRequestCountByStatus("Resolved");
            int openReq = totalReq - resolvedReq;

            int highReq = maintenanceService.getRequestCountByPriority("High");
            int criticalReq = maintenanceService.getRequestCountByPriority("Critical");

            int totalUsers = userService.getTotalUserCount();
            int studentCount = userService.getUserCountByRole(Role.STUDENT);
            int techCount = userService.getUserCountByRole(Role.TECHNICIAN);

            int totalRecords = maintenanceService.getTotalRepairRecordCount();
            double totalCost = maintenanceService.getTotalRepairCost();

            equipmentTotalLabel.setText(String.valueOf(totalEq));
            equipmentBreakdownLabel.setText(operationalEq + " Operational • " + underMaintEq + " Under Maintenance");

            requestsTotalLabel.setText(String.valueOf(totalReq));
            requestsBreakdownLabel.setText(openReq + " Open • " + resolvedReq + " Resolved");

            urgentRequestsLabel.setText(String.valueOf(highReq + criticalReq));
            userAccountsSummaryLabel.setText(
                    totalUsers + " Users (" + techCount + " Tech, " + studentCount + " Student)");

            totalCostLabel.setText(String.format(Locale.US, "$%.2f", totalCost));
            repairRecordsCountLabel.setText(totalRecords + " Completed Repair Log(s)");

            List<MaintenanceRecord> records = maintenanceService.getAllRepairRecords();
            recordsTable.setItems(FXCollections.observableArrayList(records));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load report data.\n\n" + e.getMessage());
        }
    }
}
