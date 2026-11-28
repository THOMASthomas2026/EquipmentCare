package com.equipmentcare.service;

import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.User;

import java.util.Arrays;
import java.util.Set;

/**
 * Central Role-Based Access Control (RBAC) enforcement helper.
 * All protected service and controller operations check permissions here.
 */
public final class AccessControlService {

    private static final Set<String> TECHNICIAN_UPDATABLE_STATUSES =
            Set.of("Assigned", "In Progress", "Resolved");

    private AccessControlService() {
    }

    public static User requireAuthenticated() {
        User user = AuthService.getCurrentUser();
        if (user == null) {
            throw new SecurityException("Authentication required. Please sign in first.");
        }
        if (!user.isActive()) {
            throw new SecurityException("Your account is disabled.");
        }
        return user;
    }

    public static User requireRole(Role... allowedRoles) {
        User user = requireAuthenticated();
        boolean allowed = Arrays.stream(allowedRoles).anyMatch(r -> r == user.getRole());
        if (!allowed) {
            throw new SecurityException(
                    "Access denied: role " + user.getRole() + " is not authorized for this action.");
        }
        return user;
    }

    public static User requireAdmin() {
        return requireRole(Role.ADMIN);
    }

    public static User requireTechnicianWithProfile() {
        User user = requireRole(Role.TECHNICIAN);
        if (user.getTechnicianId() == null || user.getTechnicianId() <= 0) {
            throw new SecurityException(
                    "Your technician account is not linked to a technician profile. Contact an administrator.");
        }
        return user;
    }

    public static boolean canViewRequest(User user, MaintenanceRequest request) {
        if (user == null || request == null) {
            return false;
        }
        return switch (user.getRole()) {
            case ADMIN -> true;
            case TECHNICIAN -> user.getTechnicianId() != null
                    && user.getTechnicianId().equals(request.getTechnicianId());
            case STUDENT -> request.getSubmittedByUserId() != null
                    && request.getSubmittedByUserId().equals(user.getId());
        };
    }

    public static void requireCanViewRequest(MaintenanceRequest request) {
        User user = requireAuthenticated();
        if (!canViewRequest(user, request)) {
            throw new SecurityException("Access denied: you are not authorized to view this maintenance request.");
        }
    }

    public static void requireCanUpdateRequestAsTechnician(MaintenanceRequest existing, String targetStatus) {
        User user = requireTechnicianWithProfile();
        if (existing == null || existing.getTechnicianId() == null
                || !existing.getTechnicianId().equals(user.getTechnicianId())) {
            throw new SecurityException("Access denied: this request is not assigned to you.");
        }
        if (targetStatus == null || !TECHNICIAN_UPDATABLE_STATUSES.contains(targetStatus)) {
            throw new SecurityException(
                    "Technicians can only set request status to Assigned, In Progress, or Resolved.");
        }
    }
}
