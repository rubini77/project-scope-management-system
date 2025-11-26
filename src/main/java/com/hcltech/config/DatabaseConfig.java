package com.hcltech.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.io.InputStream;
import java.util.Properties;

public class DatabaseConfig {
    private static String URL;
    private static String DB_NAME;
    private static String FULL_URL;
    private static String USERNAME;
    private static String PASSWORD;
    
    static {
        loadProperties();
        initializeDatabase();
    }
    
    private static void loadProperties() {
        Properties props = new Properties();
        
        try (InputStream input = DatabaseConfig.class.getClassLoader().getResourceAsStream("app.properties")) {
            if (input == null) {
                System.out.println("Sorry, unable to find app.properties. Using default values.");
                setDefaultProperties();
                return;
            }
            
            // Load properties file
            props.load(input);
            
            // Get database properties
            URL = props.getProperty("db.url", "jdbc:mysql://localhost:3306/");
            DB_NAME = props.getProperty("db.name", "project_scope_management");
            USERNAME = props.getProperty("db.username", "root");
            PASSWORD = props.getProperty("db.password", "password");
            
            FULL_URL = URL + DB_NAME;
            
            System.out.println("Database properties loaded successfully!");
            System.out.println("URL: " + FULL_URL);
            System.out.println("Username: " + USERNAME);
            
        } catch (Exception e) {
            System.out.println("Error loading app.properties: " + e.getMessage());
            setDefaultProperties();
        }
    }
    
    private static void setDefaultProperties() {
        URL = "jdbc:mysql://localhost:3306/";
        DB_NAME = "project_scope_management";
        USERNAME = "root";
        PASSWORD = "password";
        FULL_URL = URL + DB_NAME;
    }
    
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(FULL_URL, USERNAME, PASSWORD);
    }
    
    public static Connection getRootConnection() throws SQLException {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }
    
    private static void initializeDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            try (Connection conn = getRootConnection();
                 Statement stmt = conn.createStatement()) {
                
                // Create database if not exists
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
                stmt.executeUpdate("USE " + DB_NAME);
                
                // Create projects table with LONG/BIGINT primary key
                String createProjectsTable = """
                    CREATE TABLE IF NOT EXISTS projects (
                        project_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        project_title VARCHAR(255) NOT NULL UNIQUE,
                        trainer_name VARCHAR(255) NOT NULL,
                        start_date DATE NOT NULL,
                        end_date DATE NOT NULL,
                        delivery_mode ENUM('ONLINE', 'OFFLINE', 'HYBRID') NOT NULL,
                        participants_count INT NOT NULL,
                        training_status ENUM('PLANNED', 'COMPLETED', 'CANCELLED') NOT NULL,
                        remarks TEXT,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
                    )
                    """;
                stmt.executeUpdate(createProjectsTable);
                
                // Create technologies table with LONG foreign key
                String createTechnologiesTable = """
                    CREATE TABLE IF NOT EXISTS technologies (
                        tech_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        project_id BIGINT NOT NULL,
                        technology_name VARCHAR(100) NOT NULL,
                        FOREIGN KEY (project_id) REFERENCES projects(project_id) ON DELETE CASCADE,
                        UNIQUE KEY unique_tech_per_project (project_id, technology_name)
                    )
                    """;
                stmt.executeUpdate(createTechnologiesTable);
                
                // Create deliverables table with LONG foreign key
                String createDeliverablesTable = """
                    CREATE TABLE IF NOT EXISTS deliverables (
                        deliverable_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        project_id BIGINT NOT NULL,
                        deliverable_name VARCHAR(255) NOT NULL,
                        FOREIGN KEY (project_id) REFERENCES projects(project_id) ON DELETE CASCADE
                    )
                    """;
                stmt.executeUpdate(createDeliverablesTable);
                
                // Create milestones table with LONG foreign key
                String createMilestonesTable = """
                    CREATE TABLE IF NOT EXISTS milestones (
                        milestone_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        project_id BIGINT NOT NULL,
                        milestone_name VARCHAR(255) NOT NULL,
                        FOREIGN KEY (project_id) REFERENCES projects(project_id) ON DELETE CASCADE
                    )
                    """;
                stmt.executeUpdate(createMilestonesTable);
                
                // Create risks table with LONG foreign key
                String createRisksTable = """
                    CREATE TABLE IF NOT EXISTS risks (
                        risk_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        project_id BIGINT NOT NULL,
                        risk_description TEXT NOT NULL,
                        FOREIGN KEY (project_id) REFERENCES projects(project_id) ON DELETE CASCADE
                    )
                    """;
                stmt.executeUpdate(createRisksTable);
                
                System.out.println("Database and tables initialized successfully!");
            }
            
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL JDBC Driver not found", e);
        } catch (SQLException e) {
            System.out.println("Database initialization failed: " + e.getMessage());
        }
    }
    
    public static void testConnection() {
        try (Connection conn = getConnection()) {
            System.out.println("Database connection successful!");
            System.out.println("Connected to: " + FULL_URL);
        } catch (SQLException e) {
            System.out.println("Database connection failed: " + e.getMessage());
        }
    }
    
    // Getters for properties
    public static String getUrl() { return URL; }
    public static String getDbName() { return DB_NAME; }
    public static String getUsername() { return USERNAME; }
}
 
 