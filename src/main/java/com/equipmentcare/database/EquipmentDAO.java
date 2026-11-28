package com.equipmentcare.database;

import com.equipmentcare.model.Equipment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for CRUD and search operations on the equipment table.
 */
public class EquipmentDAO {

    public Equipment insert(Equipment equipment) throws SQLException {
        String sql = """
                INSERT INTO equipment (name, category, serial_number, location, purchase_date, condition, status)
                VALUES (?, ?, ?, ?, ?, ?, ?);
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindEquipmentParams(ps, equipment);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    equipment.setId(keys.getInt(1));
                }
            }
            return equipment;
        }
    }

    public boolean update(Equipment equipment) throws SQLException {
        String sql = """
                UPDATE equipment
                SET name = ?, category = ?, serial_number = ?, location = ?,
                    purchase_date = ?, condition = ?, status = ?
                WHERE id = ?;
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindEquipmentParams(ps, equipment);
            ps.setInt(8, equipment.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM equipment WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Equipment findById(int id) throws SQLException {
        String sql = "SELECT * FROM equipment WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    public List<Equipment> findAll() throws SQLException {
        String sql = "SELECT * FROM equipment ORDER BY id DESC;";
        List<Equipment> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Equipment> search(String query) throws SQLException {
        String sql = """
                SELECT * FROM equipment
                WHERE LOWER(name) LIKE ? OR LOWER(serial_number) LIKE ?
                ORDER BY id DESC;
                """;
        String pattern = "%" + query.trim().toLowerCase() + "%";
        List<Equipment> list = new ArrayList<>();

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean existsBySerialNumber(String serialNumber, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM equipment WHERE LOWER(serial_number) = LOWER(?) LIMIT 1;"
                : "SELECT 1 FROM equipment WHERE LOWER(serial_number) = LOWER(?) AND id <> ? LIMIT 1;";

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, serialNumber.trim());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM equipment;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM equipment WHERE status = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countRequestsForEquipment(int equipmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests WHERE equipment_id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, equipmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void bindEquipmentParams(PreparedStatement ps, Equipment equipment) throws SQLException {
        ps.setString(1, equipment.getName().trim());
        ps.setString(2, equipment.getCategory().trim());
        ps.setString(3, equipment.getSerialNumber().trim());
        ps.setString(4, equipment.getLocation().trim());
        if (equipment.getPurchaseDate() != null) {
            ps.setString(5, equipment.getPurchaseDate().toString());
        } else {
            ps.setNull(5, Types.VARCHAR);
        }
        ps.setString(6, equipment.getCondition().trim());
        ps.setString(7, equipment.getStatus().trim());
    }

    private Equipment mapRow(ResultSet rs) throws SQLException {
        String dateText = rs.getString("purchase_date");
        LocalDate purchaseDate = (dateText != null && !dateText.isBlank()) ? LocalDate.parse(dateText) : null;

        return new Equipment(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getString("serial_number"),
                rs.getString("location"),
                purchaseDate,
                rs.getString("condition"),
                rs.getString("status")
        );
    }
}
