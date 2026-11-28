package com.equipmentcare.database;

import com.equipmentcare.model.Technician;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for CRUD operations on the technicians table.
 */
public class TechnicianDAO {

    public Technician insert(Technician technician) throws SQLException {
        String sql = """
                INSERT INTO technicians (full_name, specialization, phone_number, availability_status)
                VALUES (?, ?, ?, ?);
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(ps, technician);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    technician.setId(keys.getInt(1));
                }
            }
            return technician;
        }
    }

    public boolean update(Technician technician) throws SQLException {
        String sql = """
                UPDATE technicians
                SET full_name = ?, specialization = ?, phone_number = ?, availability_status = ?
                WHERE id = ?;
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, technician);
            ps.setInt(5, technician.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM technicians WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public Technician findById(int id) throws SQLException {
        String sql = "SELECT * FROM technicians WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Technician> findAll() throws SQLException {
        String sql = "SELECT * FROM technicians ORDER BY full_name ASC;";
        List<Technician> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Technician> findAvailable() throws SQLException {
        String sql = "SELECT * FROM technicians WHERE availability_status = 'Available' ORDER BY full_name ASC;";
        List<Technician> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM technicians;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countByAvailability(String availabilityStatus) throws SQLException {
        String sql = "SELECT COUNT(*) FROM technicians WHERE availability_status = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, availabilityStatus);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countActiveRequestsForTechnician(int technicianId) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM maintenance_requests
                WHERE technician_id = ? AND status IN ('Assigned', 'In Progress');
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, technicianId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void bindParams(PreparedStatement ps, Technician technician) throws SQLException {
        ps.setString(1, technician.getFullName().trim());
        ps.setString(2, technician.getSpecialization().trim());
        ps.setString(3, technician.getPhoneNumber().trim());
        ps.setString(4, technician.getAvailabilityStatus().trim());
    }

    private Technician mapRow(ResultSet rs) throws SQLException {
        return new Technician(
                rs.getInt("id"),
                rs.getString("full_name"),
                rs.getString("specialization"),
                rs.getString("phone_number"),
                rs.getString("availability_status")
        );
    }
}
