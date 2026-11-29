package rescue.ui;

import java.util.List;
import java.util.Scanner;

import rescue.exceptions.FileOperationException;
import rescue.exceptions.RecordNotFoundException;
import rescue.exceptions.RescueException;
import rescue.model.RescueIncident;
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

    public ConsoleUI(IncidentManager manager) {
        this.manager = manager;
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
                System.out.println("  0. Exit");
                int choice = readInt("Choose an option: ");
                switch (choice) {
                    case 1:
                        reporterMenu();
                        break;
                    case 0:
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid option. Please choose 0 or 1.");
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

}