package com.equipmentcare;

import com.equipmentcare.database.Database;
import com.equipmentcare.model.Equipment;
import com.equipmentcare.service.AuthService;
import com.equipmentcare.service.EquipmentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EquipmentServiceTest {

    @TempDir
    Path tempDir;

    private Path testDbPath;
    private EquipmentService equipmentService;

    @BeforeEach
    void setUp() throws SQLException {
        AuthService.logout();
        testDbPath = tempDir.resolve("test-equipment.db");
        Database.setDatabasePath(testDbPath);
        Database.initialize();
        assertTrue(AuthService.login(AuthService.DEMO_ADMIN_USERNAME, AuthService.DEMO_ADMIN_PASSWORD));
        equipmentService = new EquipmentService();
    }

    @AfterEach
    void tearDown() {
        AuthService.logout();
        Database.resetDefaultDatabasePath();
    }

    @Test
    void databaseFileIsCreatedAutomatically() {
        assertTrue(Files.exists(testDbPath));
    }

    @Test
    void addSearchUpdateDeleteEquipmentPersistsInSqlite() throws SQLException {
        Equipment added = equipmentService.addEquipment(new Equipment(
                "Oscilloscope Tektronix",
                "Laboratory",
                "SN-TEK-101",
                "Electronics Lab 2",
                LocalDate.of(2024, 5, 10),
                "Excellent",
                "Operational"
        ));

        assertTrue(added.getId() > 0);
        assertEquals(1, equipmentService.getTotalEquipmentCount());

        List<Equipment> byName = equipmentService.searchEquipment("tektronix");
        assertEquals(1, byName.size());
        List<Equipment> bySerial = equipmentService.searchEquipment("TEK-101");
        assertEquals(1, bySerial.size());

        added.setLocation("Physics Lab 1");
        added.setStatus("Under Maintenance");
        assertTrue(equipmentService.updateEquipment(added));

        EquipmentService freshService = new EquipmentService();
        Equipment fetched = freshService.getAllEquipment().getFirst();
        assertEquals("Physics Lab 1", fetched.getLocation());
        assertEquals("Under Maintenance", fetched.getStatus());

        assertTrue(freshService.deleteEquipment(fetched.getId()));
        assertEquals(0, freshService.getTotalEquipmentCount());
        assertFalse(freshService.deleteEquipment(fetched.getId()));
    }

    @Test
    void rejectsDuplicateSerialNumberAndInvalidInputs() throws SQLException {
        equipmentService.addEquipment(new Equipment(
                "Projector Epson",
                "Audio / Visual",
                "EPS-999",
                "Lecture Hall A",
                LocalDate.of(2023, 2, 1),
                "Good",
                "Operational"
        ));

        Equipment duplicateSerial = new Equipment(
                "Another Projector",
                "Audio / Visual",
                "eps-999",
                "Lecture Hall B",
                LocalDate.of(2024, 1, 1),
                "Good",
                "Operational"
        );
        assertThrows(IllegalArgumentException.class, () -> equipmentService.addEquipment(duplicateSerial));

        Equipment futureDate = new Equipment(
                "Future Microscope",
                "Laboratory",
                "MIC-2099",
                "Bio Lab",
                LocalDate.now().plusDays(5),
                "Good",
                "Operational"
        );
        assertThrows(IllegalArgumentException.class, () -> equipmentService.addEquipment(futureDate));

        Equipment blankName = new Equipment(
                "   ",
                "Laboratory",
                "MIC-100",
                "Bio Lab",
                null,
                "Good",
                "Operational"
        );
        assertThrows(IllegalArgumentException.class, () -> equipmentService.addEquipment(blankName));
    }
}
