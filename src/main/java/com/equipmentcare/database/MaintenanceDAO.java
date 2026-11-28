package com.equipmentcare.database;

import com.equipmentcare.model.MaintenanceRecord;
import com.equipmentcare.model.MaintenanceRequest;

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
 * Data Access Object for maintenance requests and repair records.
 */
public class MaintenanceDAO {

    private static final String BASE_REQUEST_SELECT = """
            SELECT mr.id, mr.equipment_id, e.name AS equipment_name,
                   mr.problem_description, mr.priority, mr.request_date,
                   mr.technician_id, t.full_name AS technician_name,
                   mr.submitted_by_user_id, u.full_name AS submitted_by_name,
                   mr.status
            FROM maintenance_requests mr
            JOIN equipment e ON mr.equipment_id = e.id
            LEFT JOIN technicians t ON mr.technician_id = t.id
            LEFT JOIN users u ON mr.submitted_by_user_id = u.id
            """;

    private static final String BASE_RECORD_SELECT = """
            SELECT r.id, r.request_id, e.name AS equipment_name,
                   r.technician_id, t.full_name AS technician_name,
                   r.action_taken, r.completion_date, r.cost
            FROM maintenance_records r
            JOIN maintenance_requests mr ON r.request_id = mr.id
            JOIN equipment e ON mr.equipment_id = e.id
            LEFT JOIN technicians t ON r.technician_id = t.id
            """;

    public MaintenanceRequest insertRequest(MaintenanceRequest request) throws SQLException {
        String sql = """
                INSERT INTO maintenance_requests
                    (equipment_id, problem_description, priority, request_date,
                     technician_id, submitted_by_user_id, status)
                VALUES (?, ?, ?, ?, ?, ?, ?);
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindRequestParams(ps, request);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    request.setId(keys.getInt(1));
                }
            }
            return request;
        }
    }

    public boolean updateRequest(MaintenanceRequest request) throws SQLException {
        String sql = """
                UPDATE maintenance_requests
                SET equipment_id = ?, problem_description = ?, priority = ?,
                    request_date = ?, technician_id = ?, submitted_by_user_id = ?, status = ?
                WHERE id = ?;
                """;

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindRequestParams(ps, request);
            ps.setInt(8, request.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateRequestStatusOnly(int requestId, String status) throws SQLException {
        String sql = "UPDATE maintenance_requests SET status = ? WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.trim());
            ps.setInt(2, requestId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteRequest(int id) throws SQLException {
        String sql = "DELETE FROM maintenance_requests WHERE id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public MaintenanceRequest findRequestById(int id) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.id = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRequestRow(rs) : null;
            }
        }
    }

    public List<MaintenanceRequest> findAllRequests() throws SQLException {
        String sql = BASE_REQUEST_SELECT + " ORDER BY mr.id DESC;";
        return queryRequests(sql, null);
    }

    public List<MaintenanceRequest> findRequestsByStatus(String status) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " WHERE mr.status = ? ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> ps.setString(1, status));
    }

    public List<MaintenanceRequest> findRequestsByTechnician(int technicianId, String status) throws SQLException {
        boolean hasStatus = status != null && !status.isBlank() && !"All".equalsIgnoreCase(status);
        String sql = BASE_REQUEST_SELECT
                + (hasStatus ? " WHERE mr.technician_id = ? AND mr.status = ?" : " WHERE mr.technician_id = ?")
                + " ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> {
            ps.setInt(1, technicianId);
            if (hasStatus) {
                ps.setString(2, status);
            }
        });
    }

    public List<MaintenanceRequest> findRequestsBySubmitter(int userId, String status) throws SQLException {
        boolean hasStatus = status != null && !status.isBlank() && !"All".equalsIgnoreCase(status);
        String sql = BASE_REQUEST_SELECT
                + (hasStatus ? " WHERE mr.submitted_by_user_id = ? AND mr.status = ?" : " WHERE mr.submitted_by_user_id = ?")
                + " ORDER BY mr.id DESC;";
        return queryRequests(sql, ps -> {
            ps.setInt(1, userId);
            if (hasStatus) {
                ps.setString(2, status);
            }
        });
    }

    public List<MaintenanceRequest> findRecentRequests(int limit) throws SQLException {
        String sql = BASE_REQUEST_SELECT + " ORDER BY mr.id DESC LIMIT ?;";
        return queryRequests(sql, ps -> ps.setInt(1, limit));
    }

    public int countAllRequests() throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countRequestsByStatus(String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests WHERE status = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countRequestsByPriority(String priority) throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_requests WHERE priority = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, priority);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public MaintenanceRecord insertRecord(MaintenanceRecord record) throws SQLException {
        String sql = """
                INSERT INTO maintenance_records (request_id, technician_id, action_taken, completion_date, cost)
                VALUES (?, ?, ?, ?, ?);
                """;
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, record.getRequestId());
            if (record.getTechnicianId() != null) {
                ps.setInt(2, record.getTechnicianId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setString(3, record.getActionTaken().trim());
            ps.setString(4, record.getCompletionDate().toString());
            ps.setDouble(5, record.getCost());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    record.setId(keys.getInt(1));
                }
            }
            return record;
        }
    }

    public List<MaintenanceRecord> findRecordsByRequestId(int requestId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE r.request_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, requestId));
    }

    public List<MaintenanceRecord> findAllRecords() throws SQLException {
        String sql = BASE_RECORD_SELECT + " ORDER BY r.id DESC;";
        return queryRecords(sql, null);
    }

    public List<MaintenanceRecord> findRecordsByTechnician(int technicianId) throws SQLException {
        String sql = BASE_RECORD_SELECT + " WHERE r.technician_id = ? ORDER BY r.id DESC;";
        return queryRecords(sql, ps -> ps.setInt(1, technicianId));
    }

    public double sumTotalRepairCost() throws SQLException {
        String sql = "SELECT COALESCE(SUM(cost), 0.0) FROM maintenance_records;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    public int countAllRecords() throws SQLException {
        String sql = "SELECT COUNT(*) FROM maintenance_records;";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<MaintenanceRequest> queryRequests(String sql, StatementBinder binder) throws SQLException {
        List<MaintenanceRequest> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRequestRow(rs));
                }
            }
        }
        return list;
    }

    private List<MaintenanceRecord> queryRecords(String sql, StatementBinder binder) throws SQLException {
        List<MaintenanceRecord> list = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRecordRow(rs));
                }
            }
        }
        return list;
    }

    private void bindRequestParams(PreparedStatement ps, MaintenanceRequest request) throws SQLException {
        ps.setInt(1, request.getEquipmentId());
        ps.setString(2, request.getProblemDescription().trim());
        ps.setString(3, request.getPriority().trim());
        ps.setString(4, request.getRequestDate().toString());
        if (request.getTechnicianId() != null) {
            ps.setInt(5, request.getTechnicianId());
        } else {
            ps.setNull(5, Types.INTEGER);
        }
        if (request.getSubmittedByUserId() != null) {
            ps.setInt(6, request.getSubmittedByUserId());
        } else {
            ps.setNull(6, Types.INTEGER);
        }
        ps.setString(7, request.getStatus().trim());
    }

    private MaintenanceRequest mapRequestRow(ResultSet rs) throws SQLException {
        int rawTechId = rs.getInt("technician_id");
        Integer techId = rs.wasNull() ? null : rawTechId;
        int rawSubId = rs.getInt("submitted_by_user_id");
        Integer submittedByUserId = rs.wasNull() ? null : rawSubId;

        String dateText = rs.getString("request_date");
        LocalDate reqDate = (dateText != null && !dateText.isBlank()) ? LocalDate.parse(dateText) : null;

        return new MaintenanceRequest(
                rs.getInt("id"),
                rs.getInt("equipment_id"),
                rs.getString("equipment_name"),
                rs.getString("problem_description"),
                rs.getString("priority"),
                reqDate,
                techId,
                rs.getString("technician_name"),
                submittedByUserId,
                rs.getString("submitted_by_name"),
                rs.getString("status")
        );
    }

    private MaintenanceRecord mapRecordRow(ResultSet rs) throws SQLException {
        int rawTechId = rs.getInt("technician_id");
        Integer techId = rs.wasNull() ? null : rawTechId;
        String dateText = rs.getString("completion_date");
        LocalDate compDate = (dateText != null && !dateText.isBlank()) ? LocalDate.parse(dateText) : null;

        return new MaintenanceRecord(
                rs.getInt("id"),
                rs.getInt("request_id"),
                rs.getString("equipment_name"),
                techId,
                rs.getString("technician_name"),
                rs.getString("action_taken"),
                compDate,
                rs.getDouble("cost")
        );
    }
}
