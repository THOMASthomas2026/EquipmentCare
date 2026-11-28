package com.equipmentcare;

import com.equipmentcare.database.Database;
import com.equipmentcare.model.Equipment;
import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.MaintenanceRequest;
import com.equipmentcare.model.Technician;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.EquipmentService;
import com.equipmentcare.service.MaintenanceService;
import com.equipmentcare.service.TechnicianService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaintenanceAndTechnicianServiceTest {

    @TempDir
    Path tempDir;

    private EquipmentService equipmentService;
    private TechnicianService technicianService;
    private MaintenanceService maintenanceService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        Database.setDatabasePath(tempDir.resolve("test-maintenance.db"));
        Database.initialize();
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        equipmentService = new EquipmentService();
        technicianService = new TechnicianService();
        maintenanceService = new MaintenanceService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void maintenanceWorkflowTechnicianAssignmentAndSafeDelete() throws SQLException {
        Equipment eq = equipmentService.addEquipment(new Equipment(
                "Centrifuge X2",
                "Laboratory",
                "CEN-402",
                "Chem Lab 1",
                LocalDate.of(2024, 3, 15),
                "Fair",
                "Under Maintenance"
        ));

        Technician tech = technicianService.addTechnician(new Technician(
                "Grace Wanjiku",
                "Lab Instruments",
                "+254 700 123 456",
                "Available"
        ));

        MaintenanceRequest req = maintenanceService.createRequest(new MaintenanceRequest(
                eq.getId(),
                "Rotor makes loud vibration above 3000 RPM",
                "High",
                LocalDate.now(),
                null,
                "Pending"
        ));
        assertTrue(req.getId() > 0);
        assertEquals(1, maintenanceService.getRequestCountByStatus("Pending"));

        req.setTechnicianId(tech.getId());
        assertTrue(maintenanceService.updateRequest(req));
        MaintenanceRequest fetched = maintenanceService.getRequestsByStatus("Assigned").getFirst();
        assertEquals("Assigned", fetched.getStatus());
        assertEquals("Grace Wanjiku", fetched.getTechnicianName());

        assertThrows(IllegalArgumentException.class, () -> technicianService.deleteTechnician(tech.getId()));

        fetched.setStatus("Resolved");
        assertTrue(maintenanceService.updateRequest(fetched));
        MaintenanceRecord record = maintenanceService.addRepairRecord(new MaintenanceRecord(
                fetched.getId(),
                tech.getId(),
                "Replaced worn rotor bearing and balanced shaft",
                LocalDate.now(),
                45.50
        ));
        assertTrue(record.getId() > 0);

        List<MaintenanceRecord> records = maintenanceService.getRecordsForRequest(fetched.getId());
        assertEquals(1, records.size());
        assertEquals(45.50, records.getFirst().getCost());

        assertTrue(technicianService.deleteTechnician(tech.getId()));
        MaintenanceRequest afterTechDelete = maintenanceService.getRequestsByStatus("Resolved").getFirst();
        assertNull(afterTechDelete.getTechnicianId());
        assertEquals("Unassigned", afterTechDelete.getTechnicianName());
    }

    @Test
    void validatesTechnicianAndMaintenanceRules() {
        Technician badPhone = new Technician("John Doe", "IT", "123", "Available");
        assertThrows(IllegalArgumentException.class, () -> technicianService.addTechnician(badPhone));

        MaintenanceRequest assignedWithoutTech = new MaintenanceRequest(
                1, "Broken screen", "Medium", LocalDate.now(), null, "Assigned"
        );
        assertThrows(IllegalArgumentException.class, () -> maintenanceService.createRequest(assignedWithoutTech));
    }
}
