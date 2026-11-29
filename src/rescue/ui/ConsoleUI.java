package rescue.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import rescue.exceptions.FileOperationException;
import rescue.exceptions.InvalidStatusException;
import rescue.exceptions.MissingEquipmentException;
import rescue.exceptions.RecordNotFoundException;
import rescue.exceptions.RescueException;
import rescue.exceptions.TeamUnavailableException;
import rescue.model.Equipment;
import rescue.model.RescueCoordinator;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;
import rescue.service.ConcurrencyDemo;
import rescue.service.IncidentManager;

/**
 * Text menu for the system. The menu depends on WHO is using it, exactly like the
 * use case diagram: the Reporter, the Rescue coordinator or the Rescue team.
 * Every use case follows the steps of its activity diagram: invalid input shows
 * a message and the user is asked to enter the details again.
 */
public class ConsoleUI {

    private final Scanner scanner = new Scanner(System.in);
    private final IncidentManager manager;
    private final RescueCoordinator coordinator;

    public ConsoleUI(IncidentManager manager) {
        this.manager = manager;
        this.coordinator = new RescueCoordinator("C-01", "Rescue Coordinator", manager);
    }

    // ===================== main menus =====================

    public void run() {
        System.out.println("==============================================");
        System.out.println("  URBAN WILDLIFE RESCUE COORDINATION SYSTEM");
        System.out.println("==============================================");
        try {
            boolean running = true;
            while (running) {
                System.out.println();
                System.out.println("Who is using the system?");
                System.out.println("  1. Reporter");
                System.out.println("  2. Rescue coordinator");
                System.out.println("  3. Rescue team");
                System.out.println("  0. Exit");
                int choice = readInt("Choose an option: ");
                switch (choice) {
                    case 1:
                        reporterMenu();
                        break;
                    case 2:
                        coordinatorMenu();
                        break;
                    case 3:
                        rescueTeamMenu();
                        break;
                    case 0:
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid option. Please choose 0, 1, 2 or 3.");
                }
            }
        } catch (IllegalStateException e) {
            System.out.println();
            System.out.println("No more input.");
        }
        System.out.println("Goodbye!");
    }

    private void reporterMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- Reporter ---");
            System.out.println("  1. Report incident");
            System.out.println("  2. View incident");
            System.out.println("  0. Back");
            switch (readInt("Choose an option: ")) {
                case 1:
                    reportIncident();
                    break;
                case 2:
                    viewIncident();
                    break;
                case 0:
                    back = true;
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
    }

    private void coordinatorMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- Rescue coordinator ---");
            System.out.println("  1. View incident");
            System.out.println("  2. Assess incident priority");
            System.out.println("  3. Search available teams");
            System.out.println("  4. Assign rescue team");
            System.out.println("  5. Register rescue team");
            System.out.println("  6. Update incident status");
            System.out.println("  7. Generate rescue report");
            System.out.println("  8. List all incidents (most urgent first)");
            System.out.println("  9. List all rescue teams");
            System.out.println(" 10. Run concurrency demo (threads)");
            System.out.println("  0. Back");
            switch (readInt("Choose an option: ")) {
                case 1:
                    viewIncident();
                    break;
                case 2:
                    assessIncidentPriority();
                    break;
                case 3:
                    searchAvailableTeams();
                    break;
                case 4:
                    assignRescueTeam();
                    break;
                case 5:
                    registerRescueTeam();
                    break;
                case 6:
                    updateIncidentStatus();
                    break;
                case 7:
                    generateRescueReport();
                    break;
                case 8:
                    printIncidentTable(manager.getIncidentsByPriority());
                    break;
                case 9:
                    printTeamTable(manager.getAllTeams());
                    break;
                case 10:
                    runConcurrencyDemo();
                    break;
                case 0:
                    back = true;
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
    }

    private void rescueTeamMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("--- Rescue team ---");
            System.out.println("  1. View incident");
            System.out.println("  2. Update incident status");
            System.out.println("  0. Back");
            switch (readInt("Choose an option: ")) {
                case 1:
                    viewIncident();
                    break;
                case 2:
                    updateIncidentStatus();
                    break;
                case 0:
                    back = true;
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
    }

    // ===================== use cases =====================

    /** Use case 1: Report incident (Reporter). */
    private void reportIncident() {
        System.out.println();
        System.out.println("--- Report incident ---");
        while (true) {
            String type = readLine("Animal type (bird / mammal / reptile): ");
            String condition = readLine("Condition (injured / trapped / displaced / abandoned): ");
            String location = readLine("Approximate location: ");
            int count = readInt("Number of animals: ");
            boolean danger = readYesNo("Immediate danger? (y/n): ");
            String special = readLine("Special requirements (e.g. climbing equipment; animal carrier) or 'none': ");
            String contact = readLine("Your contact details: ");

            RescueIncident incident;
            try {
                incident = new RescueIncident(type, condition, location, count, danger, special, contact);
            } catch (RescueException e) {                       // invalid details -> inform and ask again
                System.out.println("Problem: " + e.getMessage());
                System.out.println("Please enter the details again.");
                System.out.println();
                continue;
            }

            try {
                String id = manager.reportIncident(incident);
                System.out.println();
                System.out.println("Incident reported successfully.");
                System.out.println("Your incident ID is " + id + ".");
                System.out.println("Priority: " + incident.getPriorityCategory()
                        + " (score " + incident.getPriorityScore() + "). Status: " + incident.getStatus());
            } catch (FileOperationException e) {
                System.out.println("Incident " + incident.getIncidentId() + " was recorded, but it could not be saved: "
                        + e.getMessage());
            } catch (RescueException e) {
                System.out.println("Problem: " + e.getMessage());
                System.out.println("Please enter the details again.");
                continue;
            }
            return;
        }
    }

    /** Use case 6: View incident (Reporter, Rescue coordinator, Rescue team). */
    private void viewIncident() {
        System.out.println();
        System.out.println("--- View incident ---");
        RescueIncident incident = askForIncident("Enter the incident ID");
        if (incident != null) {
            System.out.println();
            System.out.println(incident.describe());
        }
    }

    /** Use case 2: Assess incident priority (Rescue coordinator). */
    private void assessIncidentPriority() {
        System.out.println();
        System.out.println("--- Assess incident priority ---");
        RescueIncident incident = askForIncident("Enter the ID of the incident to assess");
        if (incident == null) {
            return;
        }
        try {
            manager.assessPriority(incident);
            manager.saveData();
            System.out.println("Priority of " + incident.getIncidentId() + ": "
                    + incident.getPriorityCategory() + " (score " + incident.getPriorityScore() + ")");
        } catch (RescueException e) {
            System.out.println("Priority could not be set: " + e.getMessage());
        }
    }

    /** Use case 3: Search available teams (Rescue coordinator). */
    private void searchAvailableTeams() {
        System.out.println();
        System.out.println("--- Search available teams ---");
        RescueIncident incident = askForPendingIncident();
        if (incident == null) {
            return;
        }
        List<RescueTeam> suitable = manager.searchAvailableTeams(incident);
        if (suitable.isEmpty()) {
            System.out.println("No suitable team was found. Incident " + incident.getIncidentId()
                    + " stays in Pending Assignment.");
            return;
        }
        System.out.println("Suitable teams for " + incident.getIncidentId() + " (best first):");
        printTeamTable(suitable);
    }

    /** Use case 4: Assign rescue team (Rescue coordinator). */
    private void assignRescueTeam() {
        System.out.println();
        System.out.println("--- Assign rescue team ---");
        RescueIncident incident = askForPendingIncident();
        if (incident == null) {
            return;
        }
        List<RescueTeam> suitable = manager.searchAvailableTeams(incident);   // included use case
        if (suitable.isEmpty()) {
            System.out.println("No suitable team was found. Incident " + incident.getIncidentId()
                    + " stays in Pending Assignment.");
            return;
        }
        System.out.println("Suitable teams for " + incident.getIncidentId() + " (best first):");
        printTeamTable(suitable);

        while (true) {
            int number = readInt("Choose a team number (0 to cancel): ");
            if (number == 0) {
                return;
            }
            if (number < 1 || number > suitable.size()) {
                System.out.println("Please choose a number from the list.");
                continue;
            }
            RescueTeam team = suitable.get(number - 1);
            try {
                coordinator.assignTeam(incident.getIncidentId(), team.getTeamId());
                System.out.println("Team " + team.getTeamId() + " has been assigned to incident "
                        + incident.getIncidentId() + ". Both are now Assigned.");
                return;
            } catch (TeamUnavailableException | MissingEquipmentException e) {
                System.out.println("Problem: " + e.getMessage());
                suitable = manager.searchAvailableTeams(incident);
                if (suitable.isEmpty()) {
                    System.out.println("No other suitable team is available.");
                    return;
                }
                System.out.println("Please choose another team:");
                printTeamTable(suitable);
            } catch (FileOperationException e) {
                System.out.println("The assignment was made but could not be saved: " + e.getMessage());
                return;
            } catch (RescueException e) {
                System.out.println("Problem: " + e.getMessage());
                return;
            }
        }
    }

    /** Use case 5: Register rescue team (Rescue coordinator). */
    private void registerRescueTeam() {
        System.out.println();
        System.out.println("--- Register rescue team ---");
        System.out.println("(separate lists with a semicolon, for example: bird; mammal)");
        while (true) {
            String id = readLine("Team ID (e.g. T-06): ");
            List<String> members = splitList(readLine("Team members: "));
            List<String> categories = splitList(readLine("Animal categories (bird / mammal / reptile): "));
            List<String> skills = splitList(readLine("Rescue skills (e.g. bird handling; rooftop rescue): "));
            List<Equipment> equipment = new ArrayList<>();
            for (String name : splitList(readLine("Equipment (e.g. climbing equipment; animal carrier): "))) {
                equipment.add(new Equipment(name));
            }
            String status = readLine("Current status (Available / Assigned / Unavailable) [Available]: ");
            if (status.isEmpty()) {
                status = RescueTeam.AVAILABLE;
            }
            int max = readInt("Maximum simultaneous incidents: ");

            try {
                RescueTeam team = new RescueTeam(id, members, categories, skills, equipment, status, max);
                coordinator.registerTeam(team);
                System.out.println("Team " + team.getTeamId() + " has been registered.");
                return;
            } catch (FileOperationException e) {
                System.out.println("The team was registered but could not be saved: " + e.getMessage());
                return;
            } catch (RescueException e) {                    // invalid details or duplicate ID
                System.out.println("Problem: " + e.getMessage());
                System.out.println("Please enter the team details again.");
                System.out.println();
            }
        }
    }

    /** Use case 7: Update incident status (Rescue coordinator, Rescue team). */
    private void updateIncidentStatus() {
        System.out.println();
        System.out.println("--- Update incident status ---");
        RescueIncident incident = askForIncident("Enter the ID of the incident to update");
        if (incident == null) {
            return;
        }
        System.out.println("Current status of " + incident.getIncidentId() + ": " + incident.getStatus());
        while (true) {
            System.out.println("New status:  1. In Progress   2. Completed   0. Cancel");
            int choice = readInt("Choose an option: ");
            String newStatus;
            if (choice == 0) {
                return;
            } else if (choice == 1) {
                newStatus = RescueIncident.IN_PROGRESS;
            } else if (choice == 2) {
                newStatus = RescueIncident.COMPLETED;
            } else {
                System.out.println("Please choose 0, 1 or 2.");
                continue;
            }
            try {
                manager.updateStatus(incident.getIncidentId(), newStatus);
                System.out.println("Status updated: " + incident.getIncidentId() + " is now " + newStatus + ".");
                if (RescueIncident.COMPLETED.equals(newStatus)) {
                    System.out.println("The assigned team is available again.");
                }
                return;
            } catch (InvalidStatusException e) {              // change not allowed -> ask again
                System.out.println("Problem: " + e.getMessage());
            } catch (FileOperationException e) {
                System.out.println("The status was updated but could not be saved: " + e.getMessage());
                return;
            } catch (RescueException e) {
                System.out.println("Problem: " + e.getMessage());
                return;
            }
        }
    }

    /** Use case 8: Generate rescue report (Rescue coordinator). */
    private void generateRescueReport() {
        System.out.println();
        try {
            String report = coordinator.generateReport();
            System.out.println(report);
            if (!report.startsWith("No incidents")) {
                System.out.println("The report was saved to data/rescue_report.txt");
            }
        } catch (RescueException e) {
            System.out.println("Problem: " + e.getMessage());
        }
    }

    // ===================== concurrency demo =====================

    private void runConcurrencyDemo() {
        System.out.println();
        System.out.println("--- Concurrency demo ---");
        System.out.println("This adds 5 sample reports using 5 threads at the same time.");
        if (!readYesNo("Continue? (y/n): ")) {
            return;
        }
        ConcurrencyDemo demo = new ConcurrencyDemo(manager);

        System.out.println();
        System.out.println("a) Processing multiple incoming reports at the same time:");
        for (String line : demo.processMultipleReports()) {
            System.out.println("   " + line);
        }

        System.out.println();
        System.out.println("b) Calculating the priority of every incident concurrently:");
        for (String line : demo.assessPrioritiesConcurrently()) {
            System.out.println("   " + line);
        }
        try {
            manager.saveData();
        } catch (FileOperationException e) {
            System.out.println("Could not save: " + e.getMessage());
        }

        System.out.println();
        System.out.println("c) Searching teams for all pending incidents at the same time:");
        Map<String, List<RescueTeam>> results = demo.searchTeamsForPendingIncidents();
        for (Map.Entry<String, List<RescueTeam>> entry : results.entrySet()) {
            List<String> ids = new ArrayList<>();
            for (RescueTeam team : entry.getValue()) {
                ids.add(team.getTeamId());
            }
            System.out.println("   " + entry.getKey() + " -> "
                    + (ids.isEmpty() ? "no suitable team" : String.join(", ", ids)));
        }
    }

    // ===================== asking for incidents =====================

    /** Asks for an incident ID until one is found. Returns null if the user cancels (empty input). */
    private RescueIncident askForIncident(String prompt) {
        while (true) {
            String id = readLine(prompt + " (press Enter to cancel): ");
            if (id.isEmpty()) {
                return null;
            }
            try {
                return manager.findIncident(id);
            } catch (RecordNotFoundException e) {            // not found -> inform and ask again
                System.out.println("Problem: " + e.getMessage() + " Please try again.");
            }
        }
    }

    /** Shows the incidents waiting for a team and asks the user to choose one. */
    private RescueIncident askForPendingIncident() {
        List<RescueIncident> pending = manager.getPendingAssignmentIncidents();
        if (pending.isEmpty()) {
            System.out.println("There are no incidents waiting for a team (Pending Assignment).");
            return null;
        }
        System.out.println("Incidents waiting for a team (most urgent first):");
        printIncidentTable(pending);
        while (true) {
            RescueIncident incident = askForIncident("Enter the incident ID");
            if (incident == null) {
                return null;
            }
            if (RescueIncident.PENDING_ASSIGNMENT.equals(incident.getStatus())) {
                return incident;
            }
            System.out.println("Incident " + incident.getIncidentId() + " is " + incident.getStatus()
                    + ", not Pending Assignment. Please choose another incident.");
        }
    }

    // ===================== printing =====================

    private void printIncidentTable(List<RescueIncident> list) {
        if (list.isEmpty()) {
            System.out.println("(no incidents)");
            return;
        }
        System.out.println(String.format("%-9s %-8s %-10s %-28s %-10s %-19s %s",
                "ID", "Animal", "Condition", "Location", "Priority", "Status", "Team"));
        for (RescueIncident i : list) {
            String team = i.getAssignedTeamId().isEmpty() ? "-" : i.getAssignedTeamId();
            System.out.println(String.format("%-9s %-8s %-10s %-28s %-10s %-19s %s",
                    i.getIncidentId(), i.getAnimal().getAnimalType(), i.getCondition(),
                    shorten(i.getLocation(), 28), i.getPriorityCategory(), i.getStatus(), team));
        }
    }

    private void printTeamTable(List<RescueTeam> list) {
        if (list.isEmpty()) {
            System.out.println("(no teams)");
            return;
        }
        System.out.println(String.format("%-4s %-7s %-16s %-12s %-9s %s",
                "No.", "Team", "Animals", "Status", "Workload", "Equipment"));
        int number = 1;
        for (RescueTeam t : list) {
            List<String> equipment = new ArrayList<>();
            for (Equipment e : t.getEquipment()) {
                equipment.add(e.getEquipmentName());
            }
            System.out.println(String.format("%-4d %-7s %-16s %-12s %-9s %s",
                    number++, t.getTeamId(), String.join("/", t.getAnimalCategories()), t.getStatus(),
                    t.getWorkload() + "/" + t.getMaxIncidents(), String.join(", ", equipment)));
        }
    }

    private String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    // ===================== reading input =====================

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new IllegalStateException("Input ended");
        }
        return scanner.nextLine().trim();
    }

    /** Asks until the user types a whole number (input validation). */
    private int readInt(String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    /** Asks until the user types y or n (input validation). */
    private boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt).toLowerCase();
            if (text.equals("y") || text.equals("yes")) {
                return true;
            } else if (text.equals("n") || text.equals("no")) {
                return false;
            }
            System.out.println("Please type y or n.");
        }
    }

    private List<String> splitList(String text) {
        List<String> items = new ArrayList<>();
        for (String item : text.replace(",", ";").split(";")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                items.add(trimmed);
            }
        }
        return items;
    }
}