package com.hcltech.psms;
 
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.Scanner;
import java.util.stream.Collectors;

import com.hcltech.config.DatabaseConfig;
import com.hcltech.entity.DeliveryMode;
import com.hcltech.entity.ProjectScope;
import com.hcltech.entity.TrainingStatus;
import com.hcltech.exception.*;
import com.hcltech.service.ProjectScopeService;
import com.hcltech.service.impl.ProjectScopeServiceImpl;
 

 
public class Main {
    private ProjectScopeService projectService;
    private Scanner scanner;
    private DateTimeFormatter dateFormatter;
    
    public Main() {
        this.projectService = new ProjectScopeServiceImpl();
        this.scanner = new Scanner(System.in);
        this.dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        
        // Test database connection
        DatabaseConfig.testConnection();
    }
    
    public void start() {
        System.out.println("=== Project Scope Management System ===");
        
        while (true) {
            displayMenu();
            int choice = getIntInput("Enter your choice: ");
            
            try {
                switch (choice) {
                    case 1 -> addProject();
                    case 2 -> viewAllProjects();
                    case 3 -> searchProjectById();
                    case 4 -> searchProjectByTrainer();
                    case 5 -> updateProject();
                    case 6 -> deleteProject();
                    case 7 -> sortProjects();
                    case 8 -> exportProjects();
                    case 9 -> importProjects();
                    case 10 -> {
                        System.out.println("Thank you for using PSMS. Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice. Please try again.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
            
            System.out.println("\nPress Enter to continue...");
            scanner.nextLine();
        }
    }
    
    private void displayMenu() {
        System.out.println("\n===== MAIN MENU =====");
        System.out.println("1. Add Project Scope");
        System.out.println("2. View All Projects");
        System.out.println("3. Search Project by ID");
        System.out.println("4. Search Project by Trainer Name");
        System.out.println("5. Update Project");
        System.out.println("6. Delete Project");
        System.out.println("7. Sort Projects");
        System.out.println("8. Export All Projects to File");
        System.out.println("9. Import Projects from File");
        System.out.println("10. Exit");
        System.out.println("=====================");
    }
    
    private void addProject() {
        System.out.println("\n--- Add New Project ---");
        
        try {
            String title = getStringInput("Project Title: ");
            String trainer = getStringInput("Trainer Name: ");
            
            List<String> technologies = getListInput("Technologies (comma separated): ");
            
            LocalDate startDate = getDateInput("Start Date (DD-MM-YYYY): ");
            LocalDate endDate = getDateInput("End Date (DD-MM-YYYY): ");
            
            System.out.println("Delivery Mode (1. Online, 2. Offline, 3. Hybrid): ");
            int modeChoice = getIntInput("Choice: ");
            ProjectScope.DeliveryMode mode = switch (modeChoice) {
                case 1 -> ProjectScope.DeliveryMode.ONLINE;
                case 2 -> ProjectScope.DeliveryMode.OFFLINE;
                case 3 -> ProjectScope.DeliveryMode.HYBRID;
                default -> throw new IllegalArgumentException("Invalid delivery mode");
            };
            
            int participants = getIntInput("Participants Count: ");
            
            List<String> deliverables = getListInput("Deliverables (comma separated): ");
            List<String> milestones = getListInput("Milestones (comma separated): ");
            List<String> risks = getListInput("Risks (comma separated): ");
            
            String remarks = getStringInput("Remarks (optional): ");
            
            ProjectScope project = new ProjectScope(
                title, trainer, technologies, startDate, endDate,
                mode, participants, deliverables, milestones, risks, remarks
            );
            
            projectService.addProject(project);
            
        } catch (DuplicateProjectException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (InvalidDateRangeException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (IncompleteScopeException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Failed to add project: " + e.getMessage());
        }
    }
    
    private void viewAllProjects() {
        System.out.println("\n--- All Projects ---");
        List<ProjectScope> projects = projectService.getAllProjects();
        
        if (projects.isEmpty()) {
            System.out.println("No projects found.");
        } else {
            projects.forEach(project -> {
                System.out.println("----------------------------------------");
                System.out.println(project);
            });
        }
    }
    
    private void searchProjectById() {
        Long id = getLongInput("Enter Project ID to search: ");
        
        try {
            ProjectScope project = projectService.getProjectById(id);
            System.out.println("\n--- Project Found ---");
            System.out.println(project);
        } catch (ProjectNotFoundException e) {
            System.out.println(e.getMessage());
        }
    }
    
    private void searchProjectByTrainer() {
        String trainer = getStringInput("Enter Trainer Name to search: ");
        
        List<ProjectScope> projects = projectService.getProjectsByTrainer(trainer);
        
        if (projects.isEmpty()) {
            System.out.println("No projects found for trainer: " + trainer);
        } else {
            System.out.println("\n--- Projects for Trainer: " + trainer + " ---");
            projects.forEach(project -> {
                System.out.println("----------------------------------------");
                System.out.println(project);
            });
        }
    }
    
    private void updateProject() {
        Long id = getLongInput("Enter Project ID to update: ");
        
        try {
            ProjectScope existingProject = projectService.getProjectById(id);
            System.out.println("Current Project Details:");
            System.out.println(existingProject);
            
            System.out.println("\nEnter new details (press Enter to keep current value):");
            
            String title = getStringInputWithDefault("Project Title", existingProject.getProjectTitle());
            String trainer = getStringInputWithDefault("Trainer Name", existingProject.getTrainerName());
            
            List<String> technologies = getListInputWithDefault("Technologies", existingProject.getTechnologies());
            
            LocalDate startDate = getDateInputWithDefault("Start Date", existingProject.getStartDate());
            LocalDate endDate = getDateInputWithDefault("End Date", existingProject.getEndDate());
            
            System.out.println("Delivery Mode (1. Online, 2. Offline, 3. Hybrid): ");
            int modeChoice = getIntInputWithDefault("Choice", 
                existingProject.getDeliveryMode().ordinal() + 1);
            ProjectScope.DeliveryMode mode = switch (modeChoice) {
                case 1 -> ProjectScope.DeliveryMode.ONLINE;
                case 2 -> ProjectScope.DeliveryMode.OFFLINE;
                case 3 -> ProjectScope.DeliveryMode.HYBRID;
                default -> throw new IllegalArgumentException("Invalid delivery mode");
            };
            
            int participants = getIntInputWithDefault("Participants Count", existingProject.getParticipantsCount());
            
            System.out.println("Training Status (1. Planned, 2. Completed, 3. Cancelled): ");
            int statusChoice = getIntInputWithDefault("Choice", 
                existingProject.getTrainingStatus().ordinal() + 1);
            ProjectScope.TrainingStatus status = switch (statusChoice) {
                case 1 -> ProjectScope.TrainingStatus.PLANNED;
                case 2 -> ProjectScope.TrainingStatus.COMPLETED;
                case 3 -> ProjectScope.TrainingStatus.CANCELLED;
                default -> throw new IllegalArgumentException("Invalid status");
            };
            
            List<String> deliverables = getListInputWithDefault("Deliverables", existingProject.getDeliverables());
            List<String> milestones = getListInputWithDefault("Milestones", existingProject.getMilestones());
            List<String> risks = getListInputWithDefault("Risks", existingProject.getRisks());
            
            String remarks = getStringInputWithDefault("Remarks", existingProject.getRemarks());
            
            ProjectScope updatedProject = new ProjectScope(
                title, trainer, technologies, startDate, endDate,
                mode, participants, deliverables, milestones, risks, remarks
            );
            
            updatedProject.setProjectId(id);
            updatedProject.setTrainingStatus(status);
            
            projectService.updateProject(updatedProject);
            
        } catch (ProjectNotFoundException e) {
            System.out.println(e.getMessage());
        } catch (InvalidDateRangeException | MissingRemarksException | IncompleteScopeException e) {
            System.out.println("Validation error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Failed to update project: " + e.getMessage());
        }
    }
    
    private void deleteProject() {
        Long id = getLongInput("Enter Project ID to delete: ");
        
        try {
            projectService.deleteProject(id);
        } catch (ProjectNotFoundException e) {
            System.out.println(e.getMessage());
        }
    }
    
    private void sortProjects() {
        System.out.println("\n--- Sort Projects ---");
        System.out.println("1. By Title");
        System.out.println("2. By Date");
        System.out.println("3. By Status");
        
        int choice = getIntInput("Choose sorting criteria: ");
        
        List<ProjectScope> sortedProjects;
        switch (choice) {
            case 1 -> {
                sortedProjects = projectService.sortProjectsByTitle();
                System.out.println("--- Projects Sorted by Title ---");
            }
            case 2 -> {
                sortedProjects = projectService.sortProjectsByDate();
                System.out.println("--- Projects Sorted by Date ---");
            }
            case 3 -> {
                sortedProjects = projectService.sortProjectsByStatus();
                System.out.println("--- Projects Sorted by Status ---");
            }
            default -> {
                System.out.println("Invalid choice.");
                return;
            }
        }
        
        if (sortedProjects.isEmpty()) {
            System.out.println("No projects found.");
        } else {
            sortedProjects.forEach(project -> {
                System.out.println("----------------------------------------");
                System.out.println(project);
            });
        }
    }
    
    private void exportProjects() {
        String filename = getStringInput("Enter filename to export (default: projects_export.csv): ");
        if (filename.trim().isEmpty()) {
            filename = "projects_export.csv";
        }
        projectService.exportToCSV(filename);
    }
    
    private void importProjects() {
        String filename = getStringInput("Enter filename to import: ");
        projectService.importFromCSV(filename);
    }
    
    // Utility input methods
    private String getStringInput(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
    
    private String getStringInputWithDefault(String prompt, String defaultValue) {
        System.out.print(prompt + " [" + defaultValue + "]: ");
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? defaultValue : input;
    }
    
    private int getIntInput(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
    
    private Long getLongInput(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Long.parseLong(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
    
    private int getIntInputWithDefault(String prompt, int defaultValue) {
        while (true) {
            try {
                System.out.print(prompt + " [" + defaultValue + "]: ");
                String input = scanner.nextLine().trim();
                return input.isEmpty() ? defaultValue : Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
    
    private LocalDate getDateInput(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                String input = scanner.nextLine().trim();
                return LocalDate.parse(input, dateFormatter);
            } catch (DateTimeParseException e) {
                System.out.println("Please enter date in DD-MM-YYYY format.");
            }
        }
    }
    
    private LocalDate getDateInputWithDefault(String prompt, LocalDate defaultValue) {
        while (true) {
            try {
                System.out.print(prompt + " [" + defaultValue.format(dateFormatter) + "]: ");
                String input = scanner.nextLine().trim();
                return input.isEmpty() ? defaultValue : LocalDate.parse(input, dateFormatter);
            } catch (DateTimeParseException e) {
                System.out.println("Please enter date in DD-MM-YYYY format.");
            }
        }
    }
    
    private List<String> getListInput(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        if (input.isEmpty()) {
            return new ArrayList<>();
        }
        return Arrays.stream(input.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
    
    private List<String> getListInputWithDefault(String prompt, List<String> defaultValue) {
        System.out.print(prompt + " [" + String.join(", ", defaultValue) + "]: ");
        String input = scanner.nextLine().trim();
        if (input.isEmpty()) {
            return new ArrayList<>(defaultValue);
        }
        return Arrays.stream(input.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
    
    public static void main(String[] args) {
        Main app = new Main();
        app.start();
    }
}
