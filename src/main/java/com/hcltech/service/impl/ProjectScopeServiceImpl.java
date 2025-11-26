package com.hcltech.service.impl;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import com.hcltech.config.DatabaseConfig;
import com.hcltech.entity.ProjectScope;
import com.hcltech.exception.*;
import com.hcltech.service.ProjectScopeService;

public class ProjectScopeServiceImpl implements ProjectScopeService {
    
    @Override
    public void addProject(ProjectScope project) throws DuplicateProjectException, 
                                                      InvalidDateRangeException, 
                                                      IncompleteScopeException {
        validateDateRange(project.getStartDate(), project.getEndDate());
        validateScopeCompleteness(project.getDeliverables(), project.getMilestones());
        validateUniqueProjectTitle(project.getProjectTitle());
        
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet generatedKeys = null;
        
        try {
            conn = DatabaseConfig.getConnection();
            conn.setAutoCommit(false);
            
            Long projectId = insertProject(conn, project);
            project.setProjectId(projectId);
            
            insertTechnologies(conn, projectId, project.getTechnologies());
            insertDeliverables(conn, projectId, project.getDeliverables());
            insertMilestones(conn, projectId, project.getMilestones());
            insertRisks(conn, projectId, project.getRisks());
            
            conn.commit();
            System.out.println("Project added successfully with ID: " + projectId);
            
        } catch (SQLException e) {
            rollbackTransaction(conn);
            throw new RuntimeException("Database error while creating project: " + e.getMessage(), e);
        } finally {
            closeResources(conn, pstmt, generatedKeys);
        }
    }
    
    @Override
    public List<ProjectScope> getAllProjects() {
        List<ProjectScope> projects = new ArrayList<>();
        String sql = "SELECT * FROM projects ORDER BY project_id";
        
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                ProjectScope project = mapResultSetToProject(rs);
                loadRelatedData(conn, project);
                project.updateTrainingStatus();
                projects.add(project);
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving projects: " + e.getMessage(), e);
        }
        
        return projects;
    }
    
    @Override
    public ProjectScope getProjectById(Long id) throws ProjectNotFoundException {
        String sql = "SELECT * FROM projects WHERE project_id = ?";
        
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setLong(1, id);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                ProjectScope project = mapResultSetToProject(rs);
                loadRelatedData(conn, project);
                project.updateTrainingStatus();
                return project;
            } else {
                throw new ProjectNotFoundException("Project not found with ID: " + id);
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error retrieving project: " + e.getMessage(), e);
        }
    }
    
    @Override
    public List<ProjectScope> getProjectsByTrainer(String trainerName) {
        List<ProjectScope> projects = new ArrayList<>();
        String sql = "SELECT * FROM projects WHERE trainer_name LIKE ? ORDER BY project_id";
        
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, "%" + trainerName + "%");
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                ProjectScope project = mapResultSetToProject(rs);
                loadRelatedData(conn, project);
                project.updateTrainingStatus();
                projects.add(project);
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error searching projects by trainer: " + e.getMessage(), e);
        }
        
        return projects;
    }
    
  @Override
    public void updateProject(ProjectScope updatedProject) throws ProjectNotFoundException, 
                                                                InvalidDateRangeException,
                                                                MissingRemarksException,
                                                                IncompleteScopeException {
        getProjectById(updatedProject.getProjectId());
        
        validateDateRange(updatedProject.getStartDate(), updatedProject.getEndDate());
        
        if (updatedProject.getTrainingStatus() == ProjectScope.TrainingStatus.CANCELLED && 
            (updatedProject.getRemarks() == null || updatedProject.getRemarks().trim().isEmpty())) {
            throw new MissingRemarksException("Remarks are mandatory when project is cancelled");
        }
        
        validateScopeCompleteness(updatedProject.getDeliverables(), updatedProject.getMilestones());
        
        Connection conn = null;
        PreparedStatement pstmt = null;
        
        try {
            conn = DatabaseConfig.getConnection();
            conn.setAutoCommit(false);
            
            updateProjectData(conn, updatedProject);
            deleteRelatedData(conn, updatedProject.getProjectId());
            
            insertTechnologies(conn, updatedProject.getProjectId(), updatedProject.getTechnologies());
            insertDeliverables(conn, updatedProject.getProjectId(), updatedProject.getDeliverables());
            insertMilestones(conn, updatedProject.getProjectId(), updatedProject.getMilestones());
            insertRisks(conn, updatedProject.getProjectId(), updatedProject.getRisks());
            
            conn.commit();
            System.out.println("Project updated successfully!");
            
        } catch (SQLException e) {
            rollbackTransaction(conn);
            throw new RuntimeException("Error updating project: " + e.getMessage(), e);
        } finally {
            closeResources(conn, pstmt, null);
        }
    }
    
    @Override
    public void deleteProject(Long id) throws ProjectNotFoundException {
        getProjectById(id);
        
        String sql = "DELETE FROM projects WHERE project_id = ?";
        
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setLong(1, id);
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                System.out.println("Project deleted successfully!");
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error deleting project: " + e.getMessage(), e);
        }
    }
    
    @Override
    public List<ProjectScope> sortProjectsByTitle() {
        return getAllProjects().stream()
                .sorted(Comparator.comparing(ProjectScope::getProjectTitle, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }
    
    @Override
    public List<ProjectScope> sortProjectsByDate() {
        return getAllProjects().stream()
                .sorted(Comparator.comparing(ProjectScope::getStartDate))
                .collect(Collectors.toList());
    }
    
    @Override
    public List<ProjectScope> sortProjectsByStatus() {
        return getAllProjects().stream()
                .sorted(Comparator.comparing(ProjectScope::getTrainingStatus))
                .collect(Collectors.toList());
    }
    
    @Override
    public void exportToCSV(String filename) {
        // Basic CSV export implementation
        try (java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.FileWriter(filename))) {
            writer.println("ProjectID,Title,Trainer,Technologies,StartDate,EndDate,DeliveryMode,Participants,Status,Deliverables,Milestones,Risks,Remarks");
            
            for (ProjectScope project : getAllProjects()) {
                String csvLine = String.format("%d,\"%s\",\"%s\",\"%s\",%s,%s,%s,%d,%s,\"%s\",\"%s\",\"%s\",\"%s\"",
                    project.getProjectId(),
                    project.getProjectTitle(),
                    project.getTrainerName(),
                    String.join(";", project.getTechnologies()),
                    project.getStartDate(),
                    project.getEndDate(),
                    project.getDeliveryMode(),
                    project.getParticipantsCount(),
                    project.getTrainingStatus(),
                    String.join(";", project.getDeliverables()),
                    String.join(";", project.getMilestones()),
                    String.join(";", project.getRisks()),
                    project.getRemarks() != null ? project.getRemarks() : ""
                );
                writer.println(csvLine);
            }
            System.out.println("Projects exported to " + filename);
        } catch (Exception e) {
            System.out.println("Error exporting to CSV: " + e.getMessage());
        }
    }
    
    @Override
    public void importFromCSV(String filename) {
        System.out.println("CSV import feature not implemented in this version");
    }
    
    @Override
    public boolean projectTitleExists(String title) {
        String sql = "SELECT COUNT(*) FROM projects WHERE LOWER(project_title) = LOWER(?)";
        
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, title.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
            
        } catch (SQLException e) {
            throw new RuntimeException("Error checking project title: " + e.getMessage(), e);
        }
    }
    
    // Validation methods
    private void validateDateRange(LocalDate startDate, LocalDate endDate) throws InvalidDateRangeException {
        if (startDate.isAfter(endDate)) {
            throw new InvalidDateRangeException("Start date must be before end date. Start: " + 
                startDate + ", End: " + endDate);
        }
    }
    
    private void validateScopeCompleteness(List<String> deliverables, List<String> milestones) 
            throws IncompleteScopeException {
        if (deliverables == null || deliverables.isEmpty()) {
            throw new IncompleteScopeException("Project must have at least 1 deliverable");
        }
        if (milestones == null || milestones.isEmpty()) {
            throw new IncompleteScopeException("Project must have at least 1 milestone");
        }
    }
    
    private void validateUniqueProjectTitle(String projectTitle) throws DuplicateProjectException {
        if (projectTitleExists(projectTitle)) {
            throw new DuplicateProjectException("Project title already exists: " + projectTitle);
        }
    }
    
    // Database operation methods
    private Long insertProject(Connection conn, ProjectScope project) throws SQLException {
        String sql = "INSERT INTO projects (project_title, trainer_name, start_date, end_date, " +
                    "delivery_mode, participants_count, training_status, remarks) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, project.getProjectTitle());
            pstmt.setString(2, project.getTrainerName());
            pstmt.setDate(3, Date.valueOf(project.getStartDate()));
            pstmt.setDate(4, Date.valueOf(project.getEndDate()));
            pstmt.setString(5, project.getDeliveryMode().name());
            pstmt.setInt(6, project.getParticipantsCount());
            pstmt.setString(7, project.getTrainingStatus().name());
            pstmt.setString(8, project.getRemarks());
            
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating project failed, no rows affected.");
            }
            
            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getLong(1);
                } else {
                    throw new SQLException("Creating project failed, no ID obtained.");
                }
            }
        }
    }
    
    private void updateProjectData(Connection conn, ProjectScope project) throws SQLException {
        String sql = "UPDATE projects SET project_title = ?, trainer_name = ?, start_date = ?, " +
                    "end_date = ?, delivery_mode = ?, participants_count = ?, " +
                    "training_status = ?, remarks = ? WHERE project_id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, project.getProjectTitle());
            pstmt.setString(2, project.getTrainerName());
            pstmt.setDate(3, Date.valueOf(project.getStartDate()));
            pstmt.setDate(4, Date.valueOf(project.getEndDate()));
            pstmt.setString(5, project.getDeliveryMode().name());
            pstmt.setInt(6, project.getParticipantsCount());
            pstmt.setString(7, project.getTrainingStatus().name());
            pstmt.setString(8, project.getRemarks());
            pstmt.setLong(9, project.getProjectId());
            pstmt.executeUpdate();
        }
    }
    
    private void insertTechnologies(Connection conn, Long projectId, List<String> technologies) throws SQLException {
        if (technologies == null || technologies.isEmpty()) return;
        
        String sql = "INSERT INTO technologies (project_id, technology_name) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (String tech : technologies) {
                pstmt.setLong(1, projectId);
                pstmt.setString(2, tech.trim());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }
    
    private void insertDeliverables(Connection conn, Long projectId, List<String> deliverables) throws SQLException {
        String sql = "INSERT INTO deliverables (project_id, deliverable_name) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (String deliverable : deliverables) {
                pstmt.setLong(1, projectId);
                pstmt.setString(2, deliverable.trim());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }
    
    private void insertMilestones(Connection conn, Long projectId, List<String> milestones) throws SQLException {
        String sql = "INSERT INTO milestones (project_id, milestone_name) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (String milestone : milestones) {
                pstmt.setLong(1, projectId);
                pstmt.setString(2, milestone.trim());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }
    
    private void insertRisks(Connection conn, Long projectId, List<String> risks) throws SQLException {
        if (risks == null || risks.isEmpty()) return;
        
        String sql = "INSERT INTO risks (project_id, risk_description) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (String risk : risks) {
                pstmt.setLong(1, projectId);
                pstmt.setString(2, risk.trim());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }
    
    private ProjectScope mapResultSetToProject(ResultSet rs) throws SQLException {
        ProjectScope project = new ProjectScope();
        project.setProjectId(rs.getLong("project_id"));
        project.setProjectTitle(rs.getString("project_title"));
        project.setTrainerName(rs.getString("trainer_name"));
        project.setStartDate(rs.getDate("start_date").toLocalDate());
        project.setEndDate(rs.getDate("end_date").toLocalDate());
        project.setDeliveryMode(ProjectScope.DeliveryMode.valueOf(rs.getString("delivery_mode")));
        project.setParticipantsCount(rs.getInt("participants_count"));
        project.setTrainingStatus(ProjectScope.TrainingStatus.valueOf(rs.getString("training_status")));
        project.setRemarks(rs.getString("remarks"));
        return project;
    }
    
    private void loadRelatedData(Connection conn, ProjectScope project) throws SQLException {
        Long projectId = project.getProjectId();
        project.setTechnologies(getTechnologies(conn, projectId));
        project.setDeliverables(getDeliverables(conn, projectId));
        project.setMilestones(getMilestones(conn, projectId));
        project.setRisks(getRisks(conn, projectId));
    }
    
    private List<String> getTechnologies(Connection conn, Long projectId) throws SQLException {
        List<String> technologies = new ArrayList<>();
        String sql = "SELECT technology_name FROM technologies WHERE project_id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, projectId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                technologies.add(rs.getString("technology_name"));
            }
        }
        return technologies;
    }
    
    private List<String> getDeliverables(Connection conn, Long projectId) throws SQLException {
        List<String> deliverables = new ArrayList<>();
        String sql = "SELECT deliverable_name FROM deliverables WHERE project_id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, projectId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                deliverables.add(rs.getString("deliverable_name"));
            }
        }
        return deliverables;
    }
    
    private List<String> getMilestones(Connection conn, Long projectId) throws SQLException {
        List<String> milestones = new ArrayList<>();
        String sql = "SELECT milestone_name FROM milestones WHERE project_id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, projectId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                milestones.add(rs.getString("milestone_name"));
            }
        }
        return milestones;
    }
    
    private List<String> getRisks(Connection conn, Long projectId) throws SQLException {
        List<String> risks = new ArrayList<>();
        String sql = "SELECT risk_description FROM risks WHERE project_id = ?";
        
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, projectId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                risks.add(rs.getString("risk_description"));
            }
        }
        return risks;
    }
    
    private void deleteRelatedData(Connection conn, Long projectId) throws SQLException {
        String[] tables = {"technologies", "deliverables", "milestones", "risks"};
        
        for (String table : tables) {
            String sql = "DELETE FROM " + table + " WHERE project_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setLong(1, projectId);
                pstmt.executeUpdate();
            }
        }
    }
    
    private void rollbackTransaction(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
                System.out.println("Transaction rolled back due to error.");
            } catch (SQLException ex) {
                System.out.println("Rollback failed: " + ex.getMessage());
            }
        }
    }
    
    private void closeResources(Connection conn, PreparedStatement pstmt, ResultSet rs) {
        try {
            if (rs != null) rs.close();
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        } catch (SQLException e) {
            System.out.println("Error closing resources: " + e.getMessage());
        }
    }
}