package com.equipmentcare.database;

import com.equipmentcare.model.Role;
import com.equipmentcare.model.User;
import com.equipmentcare.service.AuthService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

/**
 * Manages SQLite database location, connections, safe schema migrations, and demo account seeding.
 */
public final class Database {

    private static final Path DEFAULT_DB_PATH =
            Path.of(System.getProperty("user.home"), ".equipmentcare", "equipmentcare.db");

    private static volatile Path databasePath = DEFAULT_DB_PATH;

    private Database() {
    }

    public static Path getDatabasePath() {
        return databasePath;
    }

    public static void setDatabasePath(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("Database path cannot be null.");
        }
        databasePath = path;
    }

    public static void resetDefaultDatabasePath() {
        databasePath = DEFAULT_DB_PATH;
    }

    /**
     * Opens a new SQLite connection with foreign key constraints enabled.
     */
    public static Connection getConnection() throws SQLException {
        ensureParentDirectoryExists();
        String url = "jdbc:sqlite:" + databasePath.toAbsolutePath();
        Connection connection = DriverManager.getConnection(url);
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return connection;
    }

    /**
     * Creates or safely migrates the SQLite schema without losing existing data,
     * and seeds default demo accounts for ADMIN, TECHNICIAN, and STUDENT if absent.
     */
    public static void initialize() throws SQLException {
        String createEquipmentTable = """
                CREATE TABLE IF NOT EXISTS equipment (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    category TEXT NOT NULL,
                    serial_number TEXT NOT NULL UNIQUE,
                    location TEXT NOT NULL,
                    purchase_date TEXT,
                    condition TEXT NOT NULL,
                    status TEXT NOT NULL
                );
                """;

        String createTechniciansTable = """
                CREATE TABLE IF NOT EXISTS technicians (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name TEXT NOT NULL,
                    specialization TEXT NOT NULL,
                    phone_number TEXT NOT NULL,
                    availability_status TEXT NOT NULL
                );
                """;

        String createUsersTable = """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name TEXT NOT NULL,
                    username TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL CHECK(role IN ('ADMIN', 'TECHNICIAN', 'STUDENT')),
                    status TEXT NOT NULL CHECK(status IN ('ACTIVE', 'DISABLED')),
                    technician_id INTEGER UNIQUE,
                    FOREIGN KEY (technician_id) REFERENCES technicians(id) ON DELETE SET NULL
                );
                """;

        String createMaintenanceRequestsTable = """
                CREATE TABLE IF NOT EXISTS maintenance_requests (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    equipment_id INTEGER NOT NULL,
                    problem_description TEXT NOT NULL,
                    priority TEXT NOT NULL,
                    request_date TEXT NOT NULL,
                    technician_id INTEGER,
                    submitted_by_user_id INTEGER,
                    status TEXT NOT NULL,
                    FOREIGN KEY (equipment_id) REFERENCES equipment(id) ON DELETE CASCADE,
                    FOREIGN KEY (technician_id) REFERENCES technicians(id) ON DELETE SET NULL,
                    FOREIGN KEY (submitted_by_user_id) REFERENCES users(id) ON DELETE SET NULL
                );
                """;

        String createMaintenanceRecordsTable = """
                CREATE TABLE IF NOT EXISTS maintenance_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    request_id INTEGER NOT NULL,
                    technician_id INTEGER,
                    action_taken TEXT NOT NULL,
                    completion_date TEXT NOT NULL,
                    cost REAL NOT NULL DEFAULT 0.0,
                    FOREIGN KEY (request_id) REFERENCES maintenance_requests(id) ON DELETE CASCADE,
                    FOREIGN KEY (technician_id) REFERENCES technicians(id) ON DELETE SET NULL
                );
                """;

        try (Connection connection = getConnection();
             Statement stmt = connection.createStatement()) {
            stmt.execute(createEquipmentTable);
            stmt.execute(createTechniciansTable);
            stmt.execute(createUsersTable);
            stmt.execute(createMaintenanceRequestsTable);
            stmt.execute(createMaintenanceRecordsTable);

            migrateMaintenanceRequestsIfNeeded(connection);
            createIndexes(stmt);
            seedDefaultUsers(connection);
        }
    }

    private static void migrateMaintenanceRequestsIfNeeded(Connection connection) throws SQLException {
        if (!hasColumn(connection, "maintenance_requests", "submitted_by_user_id")) {
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("""
                        ALTER TABLE maintenance_requests
                        ADD COLUMN submitted_by_user_id INTEGER REFERENCES users(id) ON DELETE SET NULL;
                        """);
            }
        }
    }

    private static boolean hasColumn(Connection connection, String tableName, String columnName) throws SQLException {
        String sql = "PRAGMA table_info(" + tableName + ");";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                if (columnName.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void createIndexes(Statement stmt) throws SQLException {
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_equipment_id ON maintenance_requests(equipment_id);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_technician_id ON maintenance_requests(technician_id);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_submitted_by ON maintenance_requests(submitted_by_user_id);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_mr_status ON maintenance_requests(status);");
        stmt.execute("CREATE INDEX IF NOT EXISTS idx_records_request_id ON maintenance_records(request_id);");
    }

    private static void seedDefaultUsers(Connection connection) throws SQLException {
        if (!userExists(connection, AuthService.DEMO_ADMIN_USERNAME)) {
            insertSeedUser(
                    connection,
                    "System Administrator",
                    AuthService.DEMO_ADMIN_USERNAME,
                    AuthService.DEMO_ADMIN_PASSWORD,
                    Role.ADMIN,
                    null
            );
        }

        if (!userExists(connection, AuthService.DEMO_TECH_USERNAME)) {
            int technicianId = ensureDemoTechnicianRecord(connection);
            insertSeedUser(
                    connection,
                    "Daniel Kiprop",
                    AuthService.DEMO_TECH_USERNAME,
                    AuthService.DEMO_TECH_PASSWORD,
                    Role.TECHNICIAN,
                    technicianId
            );
        }

        if (!userExists(connection, AuthService.DEMO_STUDENT_USERNAME)) {
            insertSeedUser(
                    connection,
                    "Faith Njeri",
                    AuthService.DEMO_STUDENT_USERNAME,
                    AuthService.DEMO_STUDENT_PASSWORD,
                    Role.STUDENT,
                    null
            );
        }
    }

    private static boolean userExists(Connection connection, String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE LOWER(username) = LOWER(?) LIMIT 1;";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static int ensureDemoTechnicianRecord(Connection connection) throws SQLException {
        String findSql = """
                SELECT t.id FROM technicians t
                WHERE t.id NOT IN (SELECT technician_id FROM users WHERE technician_id IS NOT NULL)
                ORDER BY t.id ASC LIMIT 1;
                """;
        try (PreparedStatement ps = connection.prepareStatement(findSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        String insertTechSql = """
                INSERT INTO technicians (full_name, specialization, phone_number, availability_status)
                VALUES (?, ?, ?, ?);
                """;
        try (PreparedStatement ps = connection.prepareStatement(insertTechSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "Daniel Kiprop");
            ps.setString(2, "IT & Electrical Systems");
            ps.setString(3, "+254 712 345 678");
            ps.setString(4, "Available");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to create demo technician record.");
    }

    private static void insertSeedUser(Connection connection, String fullName, String username,
                                       String rawPassword, Role role, Integer technicianId) throws SQLException {
        String sql = """
                INSERT INTO users (full_name, username, password_hash, role, status, technician_id)
                VALUES (?, ?, ?, ?, ?, ?);
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, username);
            ps.setString(3, AuthService.hashPassword(rawPassword));
            ps.setString(4, role.name());
            ps.setString(5, User.STATUS_ACTIVE);
            if (technicianId != null) {
                ps.setInt(6, technicianId);
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            ps.executeUpdate();
        }
    }

    private static void ensureParentDirectoryExists() throws SQLException {
        Path parent = databasePath.toAbsolutePath().getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new SQLException("Failed to create database directory: " + parent, e);
            }
        }
    }
}
