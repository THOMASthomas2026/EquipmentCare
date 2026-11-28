package com.equipmentcare;

import com.equipmentcare.database.Database;
import com.equipmentcare.model.Equipment;
import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.Role;
import com.equipmentcare.model.Technician;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.TechnicianService;
import com.equipmentcare.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RbacAndMigrationTest {

    @TempDir
    Path tempDir;

    private EquipmentService equipmentService;
    private TechnicianService technicianService;
    private MaintenanceService maintenanceService;
    private UserService userService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("rbac-test.db"));
        Database.initialize();
        equipmentService = new EquipmentService();
        technicianService = new TechnicianService();
        maintenanceService = new MaintenanceService();
        userService = new UserService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void studentPermissionsAreStrictlyScoped() throws SQLException {
        // Admin creates equipment and a second student account
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        Equipment eq = equipmentService.addEquipment(new Equipment(
                "Router Cisco 2900", "IT & Computing", "CSC-2900",
                "Network Closet", LocalDate.of(2024, 1, 10), "Good", "Operational"));
        userService.createUser("Other Student", "student2", "pass1234", Role.STUDENT, User.STATUS_ACTIVE, null);
        AuthService.logout();

        // Student 1 submits a request
        assertTrue(AuthService.login(AuthService.DEMO_STUDENT_USERNAME, AuthService.DEMO_STUDENT_PASSWORD));
        assertEquals(1, equipmentService.getAllEquipment().size());

        MaintenanceRequest s1Req = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "No link lights on port 4", "Medium", LocalDate.now(), null, "Pending"));
        assertEquals(1, maintenanceService.getRequestsForCurrentUser("All").size());

        // Student cannot modify equipment, manage users/technicians, assign technicians, or change status
        assertThrows(SecurityException.class, () -> equipmentService.addEquipment(new Equipment(
                "Unauthorized PC", "IT", "PC-1", "Lab", null, "Good", "Operational")));
        assertThrows(SecurityException.class, () -> equipmentService.deleteEquipment(eq.getId()));
        assertThrows(SecurityException.class, () -> technicianService.getAllTechnicians());
        assertThrows(SecurityException.class, () -> userService.getAllUsers());
        assertThrows(SecurityException.class, () -> maintenanceService.getAllRequests());
        assertThrows(SecurityException.class, () -> maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "Trying to assign", "High", LocalDate.now(), 1, "Assigned")));
        s1Req.setStatus("Resolved");
        assertThrows(SecurityException.class, () -> maintenanceService.updateRequest(s1Req));
        AuthService.logout();

        // Student 2 cannot see Student 1's requests
        assertTrue(AuthService.login("student2", "pass1234"));
        assertEquals(0, maintenanceService.getRequestsForCurrentUser("All").size());
        assertThrows(SecurityException.class, () -> maintenanceService.getRequestById(s1Req.getId()));
    }

    @Test
    void technicianPermissionsAreScopedToOwnAssignedTasks() throws SQLException {
        // Admin creates equipment, a second technician + user, and two assigned requests
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        Equipment eq = equipmentService.addEquipment(new Equipment(
                "3D Printer Prusa", "Workshop / Tools", "PRS-880",
                "Maker Lab", LocalDate.of(2024, 6, 1), "Good", "Under Maintenance"));

        User demoTechUser = userService.getAllUsers().stream()
                .filter(u -> AuthService.DEMO_TECH_USERNAME.equals(u.getUsername()))
                .findFirst()
                .orElseThrow();

        Technician otherTech = technicianService.addTechnician(new Technician(
                "Other Tech", "Mechanical", "+254 711 999 000", "Available"));
        userService.createUser("Other Tech", "tech2", "pass1234", Role.TECHNICIAN, User.STATUS_ACTIVE, otherTech.getId());

        MaintenanceRequest reqForDemoTech = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "Extruder nozzle jammed", "High", LocalDate.now(), demoTechUser.getTechnicianId(), "Assigned"));
        MaintenanceRequest reqForOtherTech = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(), "Bed leveling sensor loose", "Low", LocalDate.now(), otherTech.getId(), "Assigned"));
        AuthService.logout();

        // Demo technician logs in
        assertTrue(AuthService.login(AuthService.DEMO_TECH_USERNAME, AuthService.DEMO_TECH_PASSWORD));

        List<MaintenanceRequest> myTasks = maintenanceService.getRequestsForCurrentUser("All");
        assertEquals(1, myTasks.size());
        assertEquals(reqForDemoTech.getId(), myTasks.getFirst().getId());

        // Can update own assigned task and log repair work
        assertTrue(maintenanceService.updateMyAssignedRequestStatus(reqForDemoTech.getId(), "In Progress"));
        assertTrue(maintenanceService.updateMyAssignedRequestStatus(reqForDemoTech.getId(), "Resolved"));
        MaintenanceRecord logged = maintenanceService.addRepairRecord(new MaintenanceRecord(
                reqForDemoTech.getId(), null, "Cleared nozzle and recalibrated", LocalDate.now(), 15.0));
        assertTrue(logged.getId() > 0);
        assertEquals(1, maintenanceService.getMyRepairRecords().size());

        // Cannot view or modify another technician's task
        assertThrows(SecurityException.class, () -> maintenanceService.getRequestById(reqForOtherTech.getId()));
        assertThrows(SecurityException.class,
                () -> maintenanceService.updateMyAssignedRequestStatus(reqForOtherTech.getId(), "Resolved"));
        assertThrows(SecurityException.class, () -> maintenanceService.addRepairRecord(new MaintenanceRecord(
                reqForOtherTech.getId(), null, "Unauthorized note", LocalDate.now(), 0.0)));

        // Cannot perform admin-only operations
        assertThrows(SecurityException.class, () -> equipmentService.deleteEquipment(eq.getId()));
        assertThrows(SecurityException.class, () -> equipmentService.addEquipment(new Equipment(
                "New Item", "IT", "NEW-1", "Lab", null, "Good", "Operational")));
        assertThrows(SecurityException.class, () -> technicianService.deleteTechnician(otherTech.getId()));
        assertThrows(SecurityException.class, () -> userService.getAllUsers());
    }

    @Test
    void databaseMigrationPreservesPreRbacData() throws SQLException {
        Path legacyDb = tempDir.resolve("legacy.db");
        String jdbcUrl = "jdbc:sqlite:" + legacyDb.toAbsolutePath();

        // Simulate pre-RBAC database without users table or submitted_by_user_id column
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE equipment (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        serial_number TEXT NOT NULL UNIQUE,
                        location TEXT NOT NULL,
                        purchase_date TEXT,
                        condition TEXT NOT NULL,
                        status TEXT NOT NULL
                    );
                    """);
            stmt.execute("""
                    CREATE TABLE technicians (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        full_name TEXT NOT NULL,
                        specialization TEXT NOT NULL,
                        phone_number TEXT NOT NULL,
                        availability_status TEXT NOT NULL
                    );
                    """);
            stmt.execute("""
                    CREATE TABLE maintenance_requests (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        equipment_id INTEGER NOT NULL,
                        problem_description TEXT NOT NULL,
                        priority TEXT NOT NULL,
                        request_date TEXT NOT NULL,
                        technician_id INTEGER,
                        status TEXT NOT NULL
                    );
                    """);
            stmt.execute("""
                    CREATE TABLE maintenance_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        request_id INTEGER NOT NULL,
                        technician_id INTEGER,
                        action_taken TEXT NOT NULL,
                        completion_date TEXT NOT NULL,
                        cost REAL NOT NULL DEFAULT 0.0
                    );
                    """);
            stmt.execute("""
                    INSERT INTO equipment (name, category, serial_number, location, purchase_date, condition, status)
                    VALUES ('Legacy Microscope', 'Laboratory', 'LEG-001', 'Bio Lab', '2022-09-01', 'Good', 'Operational');
                    """);
            stmt.execute("""
                    INSERT INTO maintenance_requests (equipment_id, problem_description, priority, request_date, technician_id, status)
                    VALUES (1, 'Bulb burnt out', 'Medium', '2025-02-01', NULL, 'Pending');
                    """);
        }

        Database.setDatabasePath(legacyDb);
        Database.initialize();

        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        assertEquals(1, equipmentService.getTotalEquipmentCount());
        assertEquals("Legacy Microscope", equipmentService.getAllEquipment().getFirst().getName());
        assertEquals(1, maintenanceService.getAllRequests().size());
        assertEquals("Bulb burnt out", maintenanceService.getAllRequests().getFirst().getProblemDescription());
    }
}
