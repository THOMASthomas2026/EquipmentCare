package com.equipmentcare.service;

import com.equipmentcare.database.TechnicianDAO;
import com.equipmentcare.model.Technician;
import com.equipmentcare.model.User;

import java.sql.SQLException;
import java.util.List;

/**
 * Business logic, validation, and RBAC enforcement for technician management.
 */
public class TechnicianService {

    private final TechnicianDAO technicianDAO;

    public TechnicianService() {
        this(new TechnicianDAO());
    }

    public TechnicianService(TechnicianDAO technicianDAO) {
        this.technicianDAO = technicianDAO;
    }

    public List<Technician> getAllTechnicians() throws SQLException {
        AccessControlService.requireAdmin();
        return technicianDAO.findAll();
    }

    public List<Technician> getAvailableTechnicians() throws SQLException {
        AccessControlService.requireAdmin();
        return technicianDAO.findAvailable();
    }

    public Technician getMyTechnicianProfile() throws SQLException {
        User current = AccessControlService.requireTechnicianWithProfile();
        return technicianDAO.findById(current.getTechnicianId());
    }

    public Technician addTechnician(Technician technician) throws SQLException {
        AccessControlService.requireAdmin();
        validateTechnician(technician);
        return technicianDAO.insert(technician);
    }

    public boolean updateTechnician(Technician technician) throws SQLException {
        AccessControlService.requireAdmin();
        if (technician == null || technician.getId() <= 0) {
            throw new IllegalArgumentException("Please select an existing technician to update.");
        }
        validateTechnician(technician);
        return technicianDAO.update(technician);
    }

    public boolean deleteTechnician(int technicianId) throws SQLException {
        AccessControlService.requireAdmin();
        if (technicianId <= 0) {
            throw new IllegalArgumentException("Invalid technician ID.");
        }
        int activeRequests = technicianDAO.countActiveRequestsForTechnician(technicianId);
        if (activeRequests > 0) {
            throw new IllegalArgumentException(
                    "Cannot delete technician while assigned to " + activeRequests
                            + " active maintenance request(s). Reassign or resolve those requests first.");
        }
        return technicianDAO.delete(technicianId);
    }

    public int getTotalTechnicianCount() throws SQLException {
        AccessControlService.requireAdmin();
        return technicianDAO.countAll();
    }

    public int getAvailableTechnicianCount() throws SQLException {
        AccessControlService.requireAdmin();
        return technicianDAO.countByAvailability("Available");
    }

    private void validateTechnician(Technician technician) {
        if (technician == null) {
            throw new IllegalArgumentException("Technician details cannot be empty.");
        }
        requireNotBlank(technician.getFullName(), "Full name is required.");
        requireNotBlank(technician.getSpecialization(), "Specialization is required.");
        requireNotBlank(technician.getPhoneNumber(), "Phone number is required.");
        requireNotBlank(technician.getAvailabilityStatus(), "Availability status is required.");

        String digitsOnly = technician.getPhoneNumber().replaceAll("\\D", "");
        if (digitsOnly.length() < 7) {
            throw new IllegalArgumentException("Please enter a valid phone number (at least 7 digits).");
        }
    }

    private void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
