package com.equipmentcare.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/**
 * Represents a maintenance or repair request filed for a piece of equipment.
 */
public class MaintenanceRequest {

    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);
    private final IntegerProperty equipmentId = new SimpleIntegerProperty(this, "equipmentId", 0);
    private final StringProperty equipmentName = new SimpleStringProperty(this, "equipmentName", "");
    private final StringProperty problemDescription = new SimpleStringProperty(this, "problemDescription", "");
    private final StringProperty priority = new SimpleStringProperty(this, "priority", "Medium");
    private final ObjectProperty<LocalDate> requestDate = new SimpleObjectProperty<>(this, "requestDate", LocalDate.now());
    private final ObjectProperty<Integer> technicianId = new SimpleObjectProperty<>(this, "technicianId", null);
    private final StringProperty technicianName = new SimpleStringProperty(this, "technicianName", "Unassigned");
    private final ObjectProperty<Integer> submittedByUserId = new SimpleObjectProperty<>(this, "submittedByUserId", null);
    private final StringProperty submittedByName = new SimpleStringProperty(this, "submittedByName", "Admin / System");
    private final StringProperty status = new SimpleStringProperty(this, "status", "Pending");

    public MaintenanceRequest() {
    }

    public MaintenanceRequest(int id, int equipmentId, String equipmentName, String problemDescription,
                              String priority, LocalDate requestDate, Integer technicianId,
                              String technicianName, Integer submittedByUserId, String submittedByName,
                              String status) {
        setId(id);
        setEquipmentId(equipmentId);
        setEquipmentName(equipmentName);
        setProblemDescription(problemDescription);
        setPriority(priority);
        setRequestDate(requestDate);
        setTechnicianId(technicianId);
        setTechnicianName(technicianName);
        setSubmittedByUserId(submittedByUserId);
        setSubmittedByName(submittedByName);
        setStatus(status);
    }

    public MaintenanceRequest(int id, int equipmentId, String equipmentName, String problemDescription,
                              String priority, LocalDate requestDate, Integer technicianId,
                              String technicianName, String status) {
        this(id, equipmentId, equipmentName, problemDescription, priority, requestDate,
                technicianId, technicianName, null, "Admin / System", status);
    }

    public MaintenanceRequest(int equipmentId, String problemDescription, String priority,
                              LocalDate requestDate, Integer technicianId, String status) {
        this(0, equipmentId, "", problemDescription, priority, requestDate,
                technicianId, "Unassigned", null, "Admin / System", status);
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

    public int getEquipmentId() {
        return equipmentId.get();
    }

    public void setEquipmentId(int equipmentId) {
        this.equipmentId.set(equipmentId);
    }

    public IntegerProperty equipmentIdProperty() {
        return equipmentId;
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

    public String getProblemDescription() {
        return problemDescription.get();
    }

    public void setProblemDescription(String problemDescription) {
        this.problemDescription.set(problemDescription == null ? "" : problemDescription);
    }

    public StringProperty problemDescriptionProperty() {
        return problemDescription;
    }

    public String getPriority() {
        return priority.get();
    }

    public void setPriority(String priority) {
        this.priority.set(priority == null ? "" : priority);
    }

    public StringProperty priorityProperty() {
        return priority;
    }

    public LocalDate getRequestDate() {
        return requestDate.get();
    }

    public void setRequestDate(LocalDate requestDate) {
        this.requestDate.set(requestDate);
    }

    public ObjectProperty<LocalDate> requestDateProperty() {
        return requestDate;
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

    public Integer getSubmittedByUserId() {
        return submittedByUserId.get();
    }

    public void setSubmittedByUserId(Integer submittedByUserId) {
        this.submittedByUserId.set(submittedByUserId);
    }

    public ObjectProperty<Integer> submittedByUserIdProperty() {
        return submittedByUserId;
    }

    public String getSubmittedByName() {
        return submittedByName.get();
    }

    public void setSubmittedByName(String submittedByName) {
        this.submittedByName.set(
                submittedByName == null || submittedByName.isBlank() ? "Admin / System" : submittedByName);
    }

    public StringProperty submittedByNameProperty() {
        return submittedByName;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status == null ? "" : status);
    }

    public StringProperty statusProperty() {
        return status;
    }
}
