package com.equipmentcare.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents a maintenance technician available for equipment repair assignments.
 */
public class Technician {

    private final IntegerProperty id = new SimpleIntegerProperty(this, "id", 0);
    private final StringProperty fullName = new SimpleStringProperty(this, "fullName", "");
    private final StringProperty specialization = new SimpleStringProperty(this, "specialization", "");
    private final StringProperty phoneNumber = new SimpleStringProperty(this, "phoneNumber", "");
    private final StringProperty availabilityStatus = new SimpleStringProperty(this, "availabilityStatus", "Available");

    public Technician() {
    }

    public Technician(int id, String fullName, String specialization, String phoneNumber, String availabilityStatus) {
        setId(id);
        setFullName(fullName);
        setSpecialization(specialization);
        setPhoneNumber(phoneNumber);
        setAvailabilityStatus(availabilityStatus);
    }

    public Technician(String fullName, String specialization, String phoneNumber, String availabilityStatus) {
        this(0, fullName, specialization, phoneNumber, availabilityStatus);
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

    public String getSpecialization() {
        return specialization.get();
    }

    public void setSpecialization(String specialization) {
        this.specialization.set(specialization == null ? "" : specialization);
    }

    public StringProperty specializationProperty() {
        return specialization;
    }

    public String getPhoneNumber() {
        return phoneNumber.get();
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber.set(phoneNumber == null ? "" : phoneNumber);
    }

    public StringProperty phoneNumberProperty() {
        return phoneNumber;
    }

    public String getAvailabilityStatus() {
        return availabilityStatus.get();
    }

    public void setAvailabilityStatus(String availabilityStatus) {
        this.availabilityStatus.set(availabilityStatus == null ? "" : availabilityStatus);
    }

    public StringProperty availabilityStatusProperty() {
        return availabilityStatus;
    }

    @Override
    public String toString() {
        return getFullName() + " (" + getSpecialization() + " - " + getAvailabilityStatus() + ")";
    }
}
