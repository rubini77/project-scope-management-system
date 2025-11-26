package com.hcltech.entity;
 
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
 

public class ProjectScope {
    private Long projectId;
    private String projectTitle;
    private String trainerName;
    private List<String> technologies;
    private LocalDate startDate;
    private LocalDate endDate;
    private DeliveryMode deliveryMode;
    private int participantsCount;
    private TrainingStatus trainingStatus;
    private List<String> deliverables;
    private List<String> milestones;
    private List<String> risks;
    private String remarks;
    
    public enum DeliveryMode {
        ONLINE, OFFLINE, HYBRID
    }
    
    public enum TrainingStatus {
        PLANNED, COMPLETED, CANCELLED
    }
    
    // Default constructor
    public ProjectScope() {
        this.technologies = new ArrayList<>();
        this.deliverables = new ArrayList<>();
        this.milestones = new ArrayList<>();
        this.risks = new ArrayList<>();
        this.trainingStatus = TrainingStatus.PLANNED;
    }
    
    // Constructor without ID (for new projects)
    public ProjectScope(String projectTitle, String trainerName, List<String> technologies,
                       LocalDate startDate, LocalDate endDate, DeliveryMode deliveryMode,
                       int participantsCount, List<String> deliverables, 
                       List<String> milestones, List<String> risks, String remarks) {
        this();
        this.projectTitle = projectTitle;
        this.trainerName = trainerName;
        this.technologies = new ArrayList<>(technologies);
        this.startDate = startDate;
        this.endDate = endDate;
        this.deliveryMode = deliveryMode;
        this.participantsCount = participantsCount;
        this.deliverables = new ArrayList<>(deliverables);
        this.milestones = new ArrayList<>(milestones);
        this.risks = new ArrayList<>(risks);
        this.remarks = remarks;
        updateTrainingStatus();
    }
    
    // Business Rule 2: Auto-update training status
    public void updateTrainingStatus() {
        if (this.trainingStatus != TrainingStatus.CANCELLED) {
            if (endDate.isBefore(LocalDate.now())) {
                this.trainingStatus = TrainingStatus.COMPLETED;
            } else {
                this.trainingStatus = TrainingStatus.PLANNED;
            }
        }
    }
    
    // Getters and Setters
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    
    public String getProjectTitle() { return projectTitle; }
    public void setProjectTitle(String projectTitle) { this.projectTitle = projectTitle; }
    
    public String getTrainerName() { return trainerName; }
    public void setTrainerName(String trainerName) { this.trainerName = trainerName; }
    
    public List<String> getTechnologies() { return new ArrayList<>(technologies); }
    public void setTechnologies(List<String> technologies) { 
        this.technologies = new ArrayList<>(technologies); 
    }
    
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    
    public DeliveryMode getDeliveryMode() { return deliveryMode; }
    public void setDeliveryMode(DeliveryMode deliveryMode) { this.deliveryMode = deliveryMode; }
    
    public int getParticipantsCount() { return participantsCount; }
    public void setParticipantsCount(int participantsCount) { 
        this.participantsCount = participantsCount; 
    }
    
    public TrainingStatus getTrainingStatus() { return trainingStatus; }
    public void setTrainingStatus(TrainingStatus trainingStatus) { 
        this.trainingStatus = trainingStatus; 
    }
    
    public List<String> getDeliverables() { return new ArrayList<>(deliverables); }
    public void setDeliverables(List<String> deliverables) { 
        this.deliverables = new ArrayList<>(deliverables); 
    }
    
    public List<String> getMilestones() { return new ArrayList<>(milestones); }
    public void setMilestones(List<String> milestones) { 
        this.milestones = new ArrayList<>(milestones); 
    }
    
    public List<String> getRisks() { return new ArrayList<>(risks); }
    public void setRisks(List<String> risks) { this.risks = new ArrayList<>(risks); }
    
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    
    @Override
    public String toString() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        return String.format(
            "Project ID: %d\nTitle: %s\nTrainer: %s\nTechnologies: %s\nDates: %s to %s\n" +
            "Delivery: %s\nParticipants: %d\nStatus: %s\nDeliverables: %s\n" +
            "Milestones: %s\nRisks: %s\nRemarks: %s",
            projectId, projectTitle, trainerName, technologies,
            startDate.format(formatter), endDate.format(formatter),
            deliveryMode, participantsCount, trainingStatus,
            deliverables, milestones, risks, remarks != null ? remarks : "None"
        );
    }
}