package com.equipmentcare.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents an authenticated user account with an assigned role and account status.
 */
public class User {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_DISABLED = "DISABLED";

    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);
    private final StringProperty fullName = new SimpleStringProperty(this, "fullName", "");
    private final StringProperty username = new SimpleStringProperty(this, "username", "");
    private String passwordHash = "";
    private final ObjectProperty<Role> role = new SimpleObjectProperty<>(this, "role", Role.STUDENT);
    private final StringProperty status = new SimpleStringProperty(this, "status", STATUS_ACTIVE);
    private final ObjectProperty<Integer> technicianId = new SimpleObjectProperty<>(this, "technicianId", null);
    private final StringProperty technicianName = new SimpleStringProperty(this, "technicianName", "-");

    public User() {
    }

    public User(int id, String fullName, String username, String passwordHash,
                Role role, String status, Integer technicianId, String technicianName) {
        setId(id);
        setFullName(fullName);
        setUsername(username);
        setPasswordHash(passwordHash);
        setRole(role);
        setStatus(status);
        setTechnicianId(technicianId);
        setTechnicianName(technicianName);
    }

    public User(String fullName, String username, String passwordHash,
                Role role, String status, Integer technicianId) {
        this(0, fullName, username, passwordHash, role, status, technicianId, "-");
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

    public String getFullName() {
        return fullName.get();
    }

    public void setFullName(String fullName) {
        this.fullName.set(fullName == null ? "" : fullName);
    }

    public StringProperty fullNameProperty() {
        return fullName;
    }

    public String getUsername() {
        return username.get();
    }

    public void setUsername(String username) {
        this.username.set(username == null ? "" : username);
    }

    public StringProperty usernameProperty() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash == null ? "" : passwordHash;
    }

    public Role getRole() {
        return role.get();
    }

    public void setRole(Role role) {
        this.role.set(role);
    }

    public ObjectProperty<Role> roleProperty() {
        return role;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status == null ? STATUS_ACTIVE : status);
    }

    public StringProperty statusProperty() {
        return status;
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
        this.technicianName.set(technicianName == null || technicianName.isBlank() ? "-" : technicianName);
    }

    public StringProperty technicianNameProperty() {
        return technicianName;
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equalsIgnoreCase(getStatus());
    }

    @Override
    public String toString() {
        return getFullName() + " (" + getUsername() + " - " + getRole() + ")";
    }
}
