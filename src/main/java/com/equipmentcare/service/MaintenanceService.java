package com.equipmentcare.service;

import com.equipmentcare.database.MaintenanceDAO;
import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.User;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Business logic, validation, and RBAC enforcement for maintenance requests and repair records.
 */
public class MaintenanceService {

    public static final Set<String> VALID_STATUSES = Set.of("Pending", "Assigned", "In Progress", "Resolved");
    public static final Set<String> VALID_PRIORITIES = Set.of("Low", "Medium", "High", "Critical");

    private final MaintenanceDAO maintenanceDAO;

    public MaintenanceService() {
        this(new MaintenanceDAO());
    }

    public MaintenanceService(MaintenanceDAO maintenanceDAO) {
        this.maintenanceDAO = maintenanceDAO;
    }

    public List<MaintenanceRequest> getAllRequests() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findAllRequests();
    }

    public List<MaintenanceRequest> getRequestsByStatus(String status) throws SQLException {
        return getRequestsForCurrentUser(status);
    }

    /**
     * Returns only the maintenance requests visible to the currently authenticated user's role.
     */
    public List<MaintenanceRequest> getRequestsForCurrentUser(String status) throws SQLException {
        User user = AccessControlService.requireAuthenticated();
        boolean all = status == null || status.isBlank() || "All".equalsIgnoreCase(status);

        return switch (user.getRole()) {
            case ADMIN -> all ? maintenanceDAO.findAllRequests() : maintenanceDAO.findRequestsByStatus(status);
            case TECHNICIAN -> {
                AccessControlService.requireTechnicianWithProfile();
                yield maintenanceDAO.findRequestsByTechnician(user.getTechnicianId(), status);
            }
            case STUDENT -> maintenanceDAO.findRequestsBySubmitter(user.getId(), status);
        };
    }

    public MaintenanceRequest getRequestById(int requestId) throws SQLException {
        MaintenanceRequest request = maintenanceDAO.findRequestById(requestId);
        if (request == null) {
            return null;
        }
        AccessControlService.requireCanViewRequest(request);
        return request;
    }

    public List<MaintenanceRequest> getRecentRequests(int limit) throws SQLException {
        User user = AccessControlService.requireAuthenticated();
        if (user.getRole() == Role.ADMIN) {
            return maintenanceDAO.findRecentRequests(limit);
        }
        List<MaintenanceRequest> scoped = getRequestsForCurrentUser("All");
        return scoped.size() > limit ? scoped.subList(0, limit) : scoped;
    }

    public MaintenanceRequest createRequest(MaintenanceRequest request) throws SQLException {
        User user = AccessControlService.requireRole(Role.ADMIN, Role.STUDENT);
        if (request == null) {
            throw new IllegalArgumentException("Maintenance request details cannot be empty.");
        }

        if (user.getRole() == Role.STUDENT) {
            if (request.getTechnicianId() != null) {
                throw new SecurityException("Students cannot assign technicians to maintenance requests.");
            }
            if (request.getStatus() != null && !request.getStatus().isBlank()
                    && !"Pending".equals(request.getStatus())) {
                throw new SecurityException("Students cannot set custom maintenance request statuses.");
            }
            request.setSubmittedByUserId(user.getId());
            request.setTechnicianId(null);
            request.setStatus("Pending");
            if (request.getRequestDate() == null) {
                request.setRequestDate(LocalDate.now());
            }
        } else {
            if (request.getSubmittedByUserId() == null) {
                request.setSubmittedByUserId(user.getId());
            }
            normalizeStatusForAssignment(request);
        }

        validateRequest(request);
        return maintenanceDAO.insertRequest(request);
    }

    public boolean updateRequest(MaintenanceRequest request) throws SQLException {
        User user = AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        if (request == null || request.getId() <= 0) {
            throw new IllegalArgumentException("Please select an existing maintenance request to update.");
        }

        if (user.getRole() == Role.TECHNICIAN) {
            MaintenanceRequest existing = maintenanceDAO.findRequestById(request.getId());
            if (existing == null) {
                throw new IllegalArgumentException("Maintenance request #" + request.getId() + " was not found.");
            }
            AccessControlService.requireCanUpdateRequestAsTechnician(existing, request.getStatus());
            return maintenanceDAO.updateRequestStatusOnly(existing.getId(), request.getStatus());
        }

        // ADMIN full update
        MaintenanceRequest existing = maintenanceDAO.findRequestById(request.getId());
        if (existing != null && request.getSubmittedByUserId() == null) {
            request.setSubmittedByUserId(existing.getSubmittedByUserId());
        }
        normalizeStatusForAssignment(request);
        validateRequest(request);
        return maintenanceDAO.updateRequest(request);
    }

    public boolean updateMyAssignedRequestStatus(int requestId, String newStatus) throws SQLException {
        User techUser = AccessControlService.requireTechnicianWithProfile();
        MaintenanceRequest existing = maintenanceDAO.findRequestById(requestId);
        if (existing == null) {
            throw new IllegalArgumentException("Maintenance request #" + requestId + " was not found.");
        }
        if (existing.getTechnicianId() == null || !existing.getTechnicianId().equals(techUser.getTechnicianId())) {
            throw new SecurityException("Access denied: request #" + requestId + " is not assigned to you.");
        }
        AccessControlService.requireCanUpdateRequestAsTechnician(existing, newStatus);
        return maintenanceDAO.updateRequestStatusOnly(requestId, newStatus);
    }

    public boolean deleteRequest(int requestId) throws SQLException {
        AccessControlService.requireAdmin();
        if (requestId <= 0) {
            throw new IllegalArgumentException("Invalid maintenance request ID.");
        }
        return maintenanceDAO.deleteRequest(requestId);
    }

    public MaintenanceRecord addRepairRecord(MaintenanceRecord record) throws SQLException {
        User user = AccessControlService.requireRole(Role.ADMIN, Role.TECHNICIAN);
        if (record == null || record.getRequestId() <= 0) {
            throw new IllegalArgumentException("A valid maintenance request is required for a repair record.");
        }

        MaintenanceRequest request = maintenanceDAO.findRequestById(record.getRequestId());
        if (request == null) {
            throw new IllegalArgumentException("Maintenance request #" + record.getRequestId() + " was not found.");
        }

        if (user.getRole() == Role.TECHNICIAN) {
            AccessControlService.requireTechnicianWithProfile();
            if (request.getTechnicianId() == null || !request.getTechnicianId().equals(user.getTechnicianId())) {
                throw new SecurityException(
                        "Access denied: you can only log repair work for requests assigned to you.");
            }
            record.setTechnicianId(user.getTechnicianId());
        }

        if (record.getActionTaken() == null || record.getActionTaken().isBlank()) {
            throw new IllegalArgumentException("Action taken is required for a repair record.");
        }
        if (record.getCompletionDate() == null) {
            record.setCompletionDate(LocalDate.now());
        }
        if (record.getCost() < 0) {
            throw new IllegalArgumentException("Repair cost cannot be negative.");
        }
        return maintenanceDAO.insertRecord(record);
    }

    public List<MaintenanceRecord> getRecordsForRequest(int requestId) throws SQLException {
        MaintenanceRequest request = maintenanceDAO.findRequestById(requestId);
        if (request == null) {
            return List.of();
        }
        AccessControlService.requireCanViewRequest(request);
        return maintenanceDAO.findRecordsByRequestId(requestId);
    }

    public List<MaintenanceRecord> getAllRepairRecords() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.findAllRecords();
    }

    public List<MaintenanceRecord> getMyRepairRecords() throws SQLException {
        User techUser = AccessControlService.requireTechnicianWithProfile();
        return maintenanceDAO.findRecordsByTechnician(techUser.getTechnicianId());
    }

    public int getTotalRequestCount() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countAllRequests();
    }

    public int getRequestCountByStatus(String status) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countRequestsByStatus(status);
    }

    public int getRequestCountByPriority(String priority) throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countRequestsByPriority(priority);
    }

    public int getTotalRepairRecordCount() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.countAllRecords();
    }

    public double getTotalRepairCost() throws SQLException {
        AccessControlService.requireAdmin();
        return maintenanceDAO.sumTotalRepairCost();
    }

    private void normalizeStatusForAssignment(MaintenanceRequest request) {
        if (request != null && request.getTechnicianId() != null && "Pending".equals(request.getStatus())) {
            request.setStatus("Assigned");
        }
    }

    private void validateRequest(MaintenanceRequest request) {
        if (request.getEquipmentId() <= 0) {
            throw new IllegalArgumentException("Please select an equipment item.");
        }
        if (request.getProblemDescription() == null || request.getProblemDescription().isBlank()) {
            throw new IllegalArgumentException("Problem description is required.");
        }
        if (request.getPriority() == null || !VALID_PRIORITIES.contains(request.getPriority())) {
            throw new IllegalArgumentException("Please select a valid priority.");
        }
        if (request.getRequestDate() == null) {
            throw new IllegalArgumentException("Request date is required.");
        }
        if (request.getStatus() == null || !VALID_STATUSES.contains(request.getStatus())) {
            throw new IllegalArgumentException("Please select a valid status.");
        }
        if (("Assigned".equals(request.getStatus()) || "In Progress".equals(request.getStatus()))
                && request.getTechnicianId() == null) {
            throw new IllegalArgumentException(
                    "Please assign a technician before setting status to '" + request.getStatus() + "'.");
        }
    }
}
