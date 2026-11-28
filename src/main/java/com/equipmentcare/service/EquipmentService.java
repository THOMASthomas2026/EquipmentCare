package com.equipmentcare.service;

import com.equipmentcare.database.EquipmentDAO;
import com.equipmentcare.model.Equipment;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Business logic, validation, and RBAC enforcement for equipment management.
 */
public class EquipmentService {

    private final EquipmentDAO equipmentDAO;

    public EquipmentService() {
        this(new EquipmentDAO());
    }

    public EquipmentService(EquipmentDAO equipmentDAO) {
        this.equipmentDAO = equipmentDAO;
    }

    public List<Equipment> getAllEquipment() throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.findAll();
    }

    public List<Equipment> searchEquipment(String query) throws SQLException {
        AccessControlService.requireAuthenticated();
        if (query == null || query.isBlank()) {
            return equipmentDAO.findAll();
        }
        return equipmentDAO.search(query);
    }

    public Equipment findEquipmentById(int id) throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.findById(id);
    }

    public Equipment addEquipment(Equipment equipment) throws SQLException {
        AccessControlService.requireAdmin();
        validateEquipment(equipment, false);
        return equipmentDAO.insert(equipment);
    }

    public boolean updateEquipment(Equipment equipment) throws SQLException {
        AccessControlService.requireAdmin();
        if (equipment == null || equipment.getId() <= 0) {
            throw new IllegalArgumentException("Please select an existing equipment record to update.");
        }
        validateEquipment(equipment, true);
        return equipmentDAO.update(equipment);
    }

    public boolean deleteEquipment(int equipmentId) throws SQLException {
        AccessControlService.requireAdmin();
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("Invalid equipment ID.");
        }
        return equipmentDAO.delete(equipmentId);
    }

    public int getLinkedRequestCount(int equipmentId) throws SQLException {
        AccessControlService.requireAdmin();
        return equipmentDAO.countRequestsForEquipment(equipmentId);
    }

    public int getTotalEquipmentCount() throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.countAll();
    }

    public int getEquipmentCountByStatus(String status) throws SQLException {
        AccessControlService.requireAuthenticated();
        return equipmentDAO.countByStatus(status);
    }

    private void validateEquipment(Equipment equipment, boolean isUpdate) throws SQLException {
        if (equipment == null) {
            throw new IllegalArgumentException("Equipment details cannot be empty.");
        }
        requireNotBlank(equipment.getName(), "Equipment name is required.");
        requireNotBlank(equipment.getCategory(), "Category is required.");
        requireNotBlank(equipment.getSerialNumber(), "Serial number is required.");
        requireNotBlank(equipment.getLocation(), "Location is required.");
        requireNotBlank(equipment.getCondition(), "Condition is required.");
        requireNotBlank(equipment.getStatus(), "Status is required.");

        if (equipment.getPurchaseDate() != null && equipment.getPurchaseDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Purchase date cannot be in the future.");
        }

        Integer excludeId = isUpdate ? equipment.getId() : null;
        if (equipmentDAO.existsBySerialNumber(equipment.getSerialNumber(), excludeId)) {
            throw new IllegalArgumentException(
                    "Serial number '" + equipment.getSerialNumber().trim() + "' is already registered.");
        }
    }

    private void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
