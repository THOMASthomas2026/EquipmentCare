package com.equipmentcare.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/**
 * Represents a physical piece of institutional equipment tracked by EquipmentCare.
 */
public class Equipment {

    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);
    private final StringProperty name = new SimpleStringProperty(this, "name", "");
    private final StringProperty category = new SimpleStringProperty(this, "category", "");
    private final StringProperty serialNumber = new SimpleStringProperty(this, "serialNumber", "");
    private final StringProperty location = new SimpleStringProperty(this, "location", "");
    private final ObjectProperty<LocalDate> purchaseDate = new SimpleObjectProperty<>(this, "purchaseDate", null);
    private final StringProperty condition = new SimpleStringProperty(this, "condition", "Good");
    private final StringProperty status = new SimpleStringProperty(this, "status", "Operational");

    public Equipment() {
    }

    public Equipment(int id, String name, String category, String serialNumber, String location,
                     LocalDate purchaseDate, String condition, String status) {
        setId(id);
        setName(name);
        setCategory(category);
        setSerialNumber(serialNumber);
        setLocation(location);
        setPurchaseDate(purchaseDate);
        setCondition(condition);
        setStatus(status);
    }

    public Equipment(String name, String category, String serialNumber, String location,
                     LocalDate purchaseDate, String condition, String status) {
        this(0, name, category, serialNumber, location, purchaseDate, condition, status);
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

    public String getName() {
        return name.get();
    }

    public void setName(String name) {
        this.name.set(name == null ? "" : name);
    }

    public StringProperty nameProperty() {
        return name;
    }

    public String getCategory() {
        return category.get();
    }

    public void setCategory(String category) {
        this.category.set(category == null ? "" : category);
    }

    public StringProperty categoryProperty() {
        return category;
    }

    public String getSerialNumber() {
        return serialNumber.get();
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber.set(serialNumber == null ? "" : serialNumber);
    }

    public StringProperty serialNumberProperty() {
        return serialNumber;
    }

    public String getLocation() {
        return location.get();
    }

    public void setLocation(String location) {
        this.location.set(location == null ? "" : location);
    }

    public StringProperty locationProperty() {
        return location;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate.get();
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate.set(purchaseDate);
    }

    public ObjectProperty<LocalDate> purchaseDateProperty() {
        return purchaseDate;
    }

    public String getCondition() {
        return condition.get();
    }

    public void setCondition(String condition) {
        this.condition.set(condition == null ? "" : condition);
    }

    public StringProperty conditionProperty() {
        return condition;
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

    @Override
    public String toString() {
        return getName() + " (" + getSerialNumber() + ")";
    }
}
