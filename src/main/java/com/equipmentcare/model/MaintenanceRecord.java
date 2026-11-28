package com.equipmentcare.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/**
 * Represents a completed repair or maintenance log entry linked to a maintenance request.
 */
public class MaintenanceRecord {

    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);
    private final IntegerProperty requestId = new SimpleIntegerProperty(this, "requestId", 0);
    private final StringProperty equipmentName = new SimpleStringProperty(this, "equipmentName", "");
    private final ObjectProperty<Integer> technicianId = new SimpleObjectProperty<>(this, "technicianId", null);
    private final StringProperty technicianName = new SimpleStringProperty(this, "technicianName", "Unassigned");
    private final StringProperty actionTaken = new SimpleStringProperty(this, "actionTaken", "");
    private final ObjectProperty<LocalDate> completionDate = new SimpleObjectProperty<>(this, "completionDate", LocalDate.now());
    private final DoubleProperty cost = new SimpleDoubleProperty(this, "cost", 0.0);

    public MaintenanceRecord() {
    }

    public MaintenanceRecord(int id, int requestId, String equipmentName, Integer technicianId,
                             String technicianName, String actionTaken, LocalDate completionDate, double cost) {
        setId(id);
        setRequestId(requestId);
        setEquipmentName(equipmentName);
        setTechnicianId(technicianId);
        setTechnicianName(technicianName);
        setActionTaken(actionTaken);
        setCompletionDate(completionDate);
        setCost(cost);
    }

    public MaintenanceRecord(int id, int requestId, Integer technicianId, String technicianName,
                             String actionTaken, LocalDate completionDate, double cost) {
        this(id, requestId, "", technicianId, technicianName, actionTaken, completionDate, cost);
    }

    public MaintenanceRecord(int requestId, Integer technicianId, String actionTaken,
                             LocalDate completionDate, double cost) {
        this(0, requestId, "", technicianId, "Unassigned", actionTaken, completionDate, cost);
    }

    public int getId() {
        return id.get();
    }

    public void setId(int id) {
        this.id.set(id);
    }

    public IntegerProperty idProperty() {
        return id;
    }

    public int getRequestId() {
        return requestId.get();
    }

    public void setRequestId(int requestId) {
        this.requestId.set(requestId);
    }

    public IntegerProperty requestIdProperty() {
        return requestId;
    }

    public String getEquipmentName() {
        return equipmentName.get();
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName.set(equipmentName == null ? "" : equipmentName);
    }

    public StringProperty equipmentNameProperty() {
        return equipmentName;
    }

    public Integer getTechnicianId() {
        return technicianId.get();
    }

    public void setTechnicianId(Integer technicianId) {
        this.technicianId.set(technicianId);
    }

    public ObjectProperty<Integer> technicianIdProperty() {
        return technicianId;
    }

    public String getTechnicianName() {
        return technicianName.get();
    }

    public void setTechnicianName(String technicianName) {
        this.technicianName.set(technicianName == null || technicianName.isBlank() ? "Unassigned" : technicianName);
    }

    public StringProperty technicianNameProperty() {
        return technicianName;
    }

    public String getActionTaken() {
        return actionTaken.get();
    }

    public void setActionTaken(String actionTaken) {
        this.actionTaken.set(actionTaken == null ? "" : actionTaken);
    }

    public StringProperty actionTakenProperty() {
        return actionTaken;
    }

    public LocalDate getCompletionDate() {
        return completionDate.get();
    }

    public void setCompletionDate(LocalDate completionDate) {
        this.completionDate.set(completionDate);
    }

    public ObjectProperty<LocalDate> completionDateProperty() {
        return completionDate;
    }

    public double getCost() {
        return cost.get();
    }

    public void setCost(double cost) {
        this.cost.set(cost);
    }

    public DoubleProperty costProperty() {
        return cost;
    }
}
