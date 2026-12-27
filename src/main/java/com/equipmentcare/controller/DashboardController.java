package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.database.Database;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.TechnicianService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Main navigation shell and operations dashboard controller for ADMINISTRATOR users.
 */
public class DashboardController {

    @FXML private StackPane sidebarLogoContainer;
    @FXML private Button navDashboardBtn;
    @FXML private Button navEquipmentBtn;
    @FXML private Button navMaintenanceBtn;
    @FXML private Button navTechniciansBtn;
    @FXML private Button navUsersBtn;
    @FXML private Button navReportsBtn;
    @FXML private Button logoutBtn;
    @FXML private Label signedInUserLabel;
    @FXML private Label dbPathLabel;

    @FXML private StackPane contentArea;
    @FXML private VBox dashboardOverview;

    @FXML private Label totalEquipmentLabel;
    @FXML private Label operationalEquipmentLabel;
    @FXML private Label pendingRequestsLabel;
    @FXML private Label activeRequestsLabel;
    @FXML private Label resolvedRequestsLabel;
    @FXML private Label availableTechniciansLabel;
    @FXML private Label totalTechniciansLabel;

    @FXML private TableView<MaintenanceRequest> recentRequestsTable;
    @FXML private TableColumn<MaintenanceRequest, Number> reqIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqEquipmentCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqProblemCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> reqDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqTechnicianCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqStatusCol;

    private final EquipmentService equipmentService = new EquipmentService();
    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final TechnicianService technicianService = new TechnicianService();

    @FXML
    public void initialize() {
        User admin = AccessControlService.requireAdmin();

        if (sidebarLogoContainer != null) {
            sidebarLogoContainer.getChildren().setAll(MainApp.createBrandLogo(38));
        }
        if (signedInUserLabel != null) {
            signedInUserLabel.setText(admin.getUsername() + " (" + admin.getRole().getDisplayName() + ")");
        }
        dbPathLabel.setText("DB: " + Database.getDatabasePath().getFileName());

        reqIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        reqEquipmentCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        reqProblemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        reqPriorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        reqDateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        reqTechnicianCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        reqStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());

        recentRequestsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        recentRequestsTable.setPlaceholder(new Label("No maintenance requests recorded yet."));

        refreshDashboard();
    }

    @FXML
    public void showDashboard() {
        AccessControlService.requireAdmin();
        setActiveNav(navDashboardBtn);
        contentArea.getChildren().setAll(dashboardOverview);
        refreshDashboard();
    }

    @FXML
    public void showEquipment() {
        loadAdminView("/com/equipmentcare/view/equipment.fxml", navEquipmentBtn);
    }

    @FXML
    public void showMaintenance() {
        loadAdminView("/com/equipmentcare/view/maintenance.fxml", navMaintenanceBtn);
    }

    @FXML
    public void showTechnicians() {
        loadAdminView("/com/equipmentcare/view/technicians.fxml", navTechniciansBtn);
    }

    @FXML
    public void showUsers() {
        loadAdminView("/com/equipmentcare/view/users.fxml", navUsersBtn);
    }

    @FXML
    public void showReports() {
        loadAdminView("/com/equipmentcare/view/reports.fxml", navReportsBtn);
    }

    @FXML
    public void handleLogout() {
        boolean confirmed = MainApp.showConfirmation(
                "Confirm Logout",
                "Are you sure you want to log out of SIT EquipmentCare?"
        );
        if (confirmed) {
            MainApp.logout();
        }
    }

    @FXML
    public void refreshDashboard() {
        AccessControlService.requireAdmin();
        try {
            int totalEquipment = equipmentService.getTotalEquipmentCount();
            int operationalEquipment = equipmentService.getEquipmentCountByStatus("Operational");
            int pendingRequests = maintenanceService.getRequestCountByStatus("Pending");
            int assignedRequests = maintenanceService.getRequestCountByStatus("Assigned");
            int inProgressRequests = maintenanceService.getRequestCountByStatus("In Progress");
            int resolvedRequests = maintenanceService.getRequestCountByStatus("Resolved");
            int availableTechs = technicianService.getAvailableTechnicianCount();
            int totalTechs = technicianService.getTotalTechnicianCount();

            totalEquipmentLabel.setText(String.valueOf(totalEquipment));
            operationalEquipmentLabel.setText(operationalEquipment + " Operational");
            pendingRequestsLabel.setText(String.valueOf(pendingRequests));
            activeRequestsLabel.setText(String.valueOf(assignedRequests + inProgressRequests));
            resolvedRequestsLabel.setText(resolvedRequests + " Resolved total");
            availableTechniciansLabel.setText(String.valueOf(availableTechs));
            totalTechniciansLabel.setText(totalTechs + " Registered total");

            List<MaintenanceRequest> recent = maintenanceService.getRecentRequests(10);
            recentRequestsTable.setItems(FXCollections.observableArrayList(recent));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Unable to load dashboard statistics.\n\n" + e.getMessage());
        }
    }

    private void loadAdminView(String fxmlPath, Button activeButton) {
        AccessControlService.requireAdmin();
        try {
            URL resource = getClass().getResource(fxmlPath);
            if (resource == null) {
                throw new IOException("View resource not found: " + fxmlPath);
            }
            Node view = FXMLLoader.load(resource);
            contentArea.getChildren().setAll(view);
            setActiveNav(activeButton);
        } catch (IOException e) {
            MainApp.showError("Navigation Error", "Could not open the requested screen.\n\n" + e.getMessage());
        } catch (SecurityException e) {
            MainApp.showError("Access Denied", e.getMessage());
        }
    }

    private void setActiveNav(Button activeButton) {
        List<Button> navButtons = List.of(
                navDashboardBtn, navEquipmentBtn, navMaintenanceBtn,
                navTechniciansBtn, navUsersBtn, navReportsBtn
        );
        for (Button btn : navButtons) {
            if (btn != null) {
                btn.getStyleClass().remove("nav-button-active");
            }
        }
        if (activeButton != null && !activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }
}
