package com.equipmentcare.controller;

import com.equipmentcare.MainApp;
import com.equipmentcare.model.Equipment;
import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AccessControlService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.util.AvatarAssets;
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
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Role-specific portal controller for STUDENT users.
 * Students can browse equipment, submit requests, and track only their own requests.
 */
public class StudentDashboardController {

    @FXML private StackPane sidebarLogoContainer;
    @FXML private StackPane sidebarAvatarContainer;
    @FXML private Button navOverviewBtn;
    @FXML private Button navEquipmentBtn;
    @FXML private Button navSubmitBtn;
    @FXML private Button navMyRequestsBtn;
    @FXML private Label signedInUserLabel;

    @FXML private VBox overviewPane;
    @FXML private VBox equipmentPane;
    @FXML private VBox submitPane;
    @FXML private VBox requestsPane;

    @FXML private Label pendingCountLabel;
    @FXML private Label activeCountLabel;
    @FXML private Label resolvedCountLabel;

    @FXML private TableView<MaintenanceRequest> overviewRequestsTable;
    @FXML private TableColumn<MaintenanceRequest, Number> ovIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovProblemCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> ovDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovTechCol;
    @FXML private TableColumn<MaintenanceRequest, String> ovStatusCol;

    @FXML private TextField equipmentSearchField;
    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Number> eqIdCol;
    @FXML private TableColumn<Equipment, String> eqNameCol;
    @FXML private TableColumn<Equipment, String> eqCategoryCol;
    @FXML private TableColumn<Equipment, String> eqSerialCol;
    @FXML private TableColumn<Equipment, String> eqLocationCol;
    @FXML private TableColumn<Equipment, String> eqConditionCol;
    @FXML private TableColumn<Equipment, String> eqStatusCol;

    @FXML private ComboBox<Equipment> requestEquipmentCombo;
    @FXML private TextArea problemArea;
    @FXML private ComboBox<String> priorityCombo;

    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private TableView<MaintenanceRequest> myRequestsTable;
    @FXML private TableColumn<MaintenanceRequest, Number> reqIdCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqEquipCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqProblemCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqPriorityCol;
    @FXML private TableColumn<MaintenanceRequest, LocalDate> reqDateCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqTechCol;
    @FXML private TableColumn<MaintenanceRequest, String> reqStatusCol;

    @FXML private TableView<MaintenanceRecord> myRequestRecordsTable;
    @FXML private TableColumn<MaintenanceRecord, String> recTechCol;
    @FXML private TableColumn<MaintenanceRecord, String> recActionCol;
    @FXML private TableColumn<MaintenanceRecord, LocalDate> recDateCol;

    private final EquipmentService equipmentService = new EquipmentService();
    private final MaintenanceService maintenanceService = new MaintenanceService();

    @FXML
    public void initialize() {
        User student = AccessControlService.requireRole(Role.STUDENT);

        if (sidebarLogoContainer != null) {
            sidebarLogoContainer.getChildren().setAll(MainApp.createBrandLogo(38));
        }
        signedInUserLabel.setText(student.getFullName() + " (" + student.getUsername() + ")");
        sidebarAvatarContainer.getChildren().setAll(AvatarAssets.createAvatar(student.getFullName(), 34));

        configureTables();
        configureForms();

        myRequestsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                loadRecordsForSelectedRequest(selected.getId());
            } else {
                myRequestRecordsTable.getItems().clear();
            }
        });

        equipmentSearchField.setOnAction(event -> handleEquipmentSearch());

        showOverview();
        refreshAll();
    }

    @FXML
    public void showOverview() {
        AccessControlService.requireRole(Role.STUDENT);
        switchPane(overviewPane, navOverviewBtn);
        refreshAll();
    }

    @FXML
    public void showEquipment() {
        AccessControlService.requireRole(Role.STUDENT);
        switchPane(equipmentPane, navEquipmentBtn);
        loadEquipment(null);
    }

    @FXML
    public void showSubmitRequest() {
        AccessControlService.requireRole(Role.STUDENT);
        switchPane(submitPane, navSubmitBtn);
        loadEquipmentDropdown();
    }

    @FXML
    public void showMyRequests() {
        AccessControlService.requireRole(Role.STUDENT);
        switchPane(requestsPane, navMyRequestsBtn);
        loadMyRequests();
    }

    @FXML
    public void refreshAll() {
        AccessControlService.requireRole(Role.STUDENT);
        loadOverview();
        loadEquipment(equipmentSearchField.getText());
        loadEquipmentDropdown();
        loadMyRequests();
    }

    @FXML
    public void handleEquipmentSearch() {
        AccessControlService.requireRole(Role.STUDENT);
        loadEquipment(equipmentSearchField.getText());
    }

    @FXML
    public void handleClearEquipmentSearch() {
        AccessControlService.requireRole(Role.STUDENT);
        equipmentSearchField.clear();
        loadEquipment(null);
    }

    @FXML
    public void handleReportSelectedEquipment() {
        AccessControlService.requireRole(Role.STUDENT);
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        showSubmitRequest();
        if (selected != null) {
            requestEquipmentCombo.getItems().stream()
                    .filter(eq -> eq.getId() == selected.getId())
                    .findFirst()
                    .ifPresent(requestEquipmentCombo::setValue);
        }
    }

    @FXML
    public void handleSubmitRequest() {
        AccessControlService.requireRole(Role.STUDENT);
        Equipment selectedEquipment = requestEquipmentCombo.getValue();
        int equipmentId = selectedEquipment != null ? selectedEquipment.getId() : 0;

        try {
            MaintenanceRequest request = new MaintenanceRequest(
                    equipmentId,
                    problemArea.getText(),
                    priorityCombo.getValue(),
                    LocalDate.now(),
                    null,
                    "Pending"
            );
            maintenanceService.createRequest(request);
            handleClearSubmitForm();
            refreshAll();
            MainApp.showInfo("Request Submitted",
                    "Maintenance request #" + request.getId() + " has been submitted with status 'Pending'.");
            showMyRequests();
        } catch (IllegalArgumentException | SecurityException e) {
            MainApp.showError("Submission Error", e.getMessage());
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not submit maintenance request.\n\n" + e.getMessage());
        }
    }

    @FXML
    public void handleClearSubmitForm() {
        requestEquipmentCombo.setValue(null);
        problemArea.clear();
        priorityCombo.setValue("Medium");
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
        ovTechCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        ovStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        overviewRequestsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        overviewRequestsTable.setPlaceholder(new Label("You have not submitted any maintenance requests yet."));

        eqIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        eqNameCol.setCellValueFactory(cell -> cell.getValue().nameProperty());
        eqCategoryCol.setCellValueFactory(cell -> cell.getValue().categoryProperty());
        eqSerialCol.setCellValueFactory(cell -> cell.getValue().serialNumberProperty());
        eqLocationCol.setCellValueFactory(cell -> cell.getValue().locationProperty());
        eqConditionCol.setCellValueFactory(cell -> cell.getValue().conditionProperty());
        eqStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        equipmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        equipmentTable.setPlaceholder(new Label("No equipment records available."));

        reqIdCol.setCellValueFactory(cell -> cell.getValue().idProperty());
        reqEquipCol.setCellValueFactory(cell -> cell.getValue().equipmentNameProperty());
        reqProblemCol.setCellValueFactory(cell -> cell.getValue().problemDescriptionProperty());
        reqPriorityCol.setCellValueFactory(cell -> cell.getValue().priorityProperty());
        reqDateCol.setCellValueFactory(cell -> cell.getValue().requestDateProperty());
        reqTechCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        reqStatusCol.setCellValueFactory(cell -> cell.getValue().statusProperty());
        myRequestsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        myRequestsTable.setPlaceholder(new Label("No requests match this status filter."));

        recTechCol.setCellValueFactory(cell -> cell.getValue().technicianNameProperty());
        recActionCol.setCellValueFactory(cell -> cell.getValue().actionTakenProperty());
        recDateCol.setCellValueFactory(cell -> cell.getValue().completionDateProperty());
        myRequestRecordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        myRequestRecordsTable.setPlaceholder(new Label("Select one of your requests to see technician repair updates."));
    }

    private void configureForms() {
        priorityCombo.setItems(FXCollections.observableArrayList("Low", "Medium", "High"));
        priorityCombo.setValue("Medium");

        statusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Pending", "Assigned", "In Progress", "Resolved"
        ));
        statusFilterCombo.setValue("All");
        statusFilterCombo.setOnAction(event -> loadMyRequests());

        requestEquipmentCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Equipment eq) {
                return eq == null ? "" : eq.getName() + " (" + eq.getSerialNumber() + " - " + eq.getLocation() + ")";
            }

            @Override
            public Equipment fromString(String s) {
                return null;
            }
        });
    }

    private void loadOverview() {
        try {
            List<MaintenanceRequest> myAll = maintenanceService.getRequestsForCurrentUser("All");
            long pending = myAll.stream().filter(r -> "Pending".equals(r.getStatus())).count();
            long active = myAll.stream()
                    .filter(r -> "Assigned".equals(r.getStatus()) || "In Progress".equals(r.getStatus()))
                    .count();
            long resolved = myAll.stream().filter(r -> "Resolved".equals(r.getStatus())).count();

            pendingCountLabel.setText(String.valueOf(pending));
            activeCountLabel.setText(String.valueOf(active));
            resolvedCountLabel.setText(String.valueOf(resolved));

            List<MaintenanceRequest> recent = myAll.size() > 10 ? myAll.subList(0, 10) : myAll;
            overviewRequestsTable.setItems(FXCollections.observableArrayList(recent));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load your overview.\n\n" + e.getMessage());
        }
    }

    private void loadEquipment(String query) {
        try {
            equipmentTable.setItems(FXCollections.observableArrayList(equipmentService.searchEquipment(query)));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load available equipment.\n\n" + e.getMessage());
        }
    }

    private void loadEquipmentDropdown() {
        try {
            requestEquipmentCombo.setItems(FXCollections.observableArrayList(equipmentService.getAllEquipment()));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load equipment list.\n\n" + e.getMessage());
        }
    }

    private void loadMyRequests() {
        try {
            List<MaintenanceRequest> list = maintenanceService.getRequestsForCurrentUser(statusFilterCombo.getValue());
            myRequestsTable.setItems(FXCollections.observableArrayList(list));
        } catch (SQLException e) {
            MainApp.showError("Database Error", "Could not load your maintenance requests.\n\n" + e.getMessage());
        }
    }

    private void loadRecordsForSelectedRequest(int requestId) {
        try {
            myRequestRecordsTable.setItems(
                    FXCollections.observableArrayList(maintenanceService.getRecordsForRequest(requestId)));
        } catch (SQLException | SecurityException e) {
            MainApp.showError("Access Error", e.getMessage());
        }
    }

    private void switchPane(VBox targetPane, Button activeButton) {
        for (VBox pane : List.of(overviewPane, equipmentPane, submitPane, requestsPane)) {
            boolean show = pane == targetPane;
            pane.setVisible(show);
            pane.setManaged(show);
        }
        for (Button btn : List.of(navOverviewBtn, navEquipmentBtn, navSubmitBtn, navMyRequestsBtn)) {
            btn.getStyleClass().remove("nav-button-active");
        }
        if (!activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }
}
