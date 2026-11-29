package rescue;

import java.util.ArrayList;
import java.util.Arrays;

import rescue.exceptions.InvalidAnimalTypeException;
import rescue.exceptions.InvalidPriorityException;
import rescue.exceptions.InvalidTeamException;
import rescue.exceptions.MissingLocationException;
import rescue.model.Equipment;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;
import rescue.service.PriorityCalculator;

/**
 * Simple self-checking tests (no extra libraries needed).
 *
 * Run from the project folder:
 *   javac -d out $(find src test -name "*.java")
 *   java -cp out rescue.SystemTests
 */
public class SystemTests {

    private interface Check {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("=== Urban Wildlife Rescue Coordination System: tests ===");
        System.out.println();

        section("Incident validation (exception handling)");
        testValidIncident();
        expectThrows("T02 Invalid animal type is rejected", InvalidAnimalTypeException.class,
                () -> new RescueIncident("dragon", "injured", "Park", 1, false, "none", "077"));
        expectThrows("T03 Missing location is rejected", MissingLocationException.class,
                () -> new RescueIncident("bird", "injured", "   ", 1, false, "none", "077"));
        expectThrows("T04 Zero animals is rejected (invalid priority information)", InvalidPriorityException.class,
                () -> new RescueIncident("bird", "injured", "Park", 0, false, "none", "077"));
        expectThrows("T05 Invalid condition is rejected (invalid priority information)", InvalidPriorityException.class,
                () -> new RescueIncident("bird", "sleepy", "Park", 1, false, "none", "077"));

        section("Priority calculation");
        testPriorityCritical();
        testPriorityLow();
        testCategoryBoundaries();

        section("Rescue team validation");
        testValidTeam();
        expectThrows("T10 Team without members is rejected", InvalidTeamException.class,
                () -> new RescueTeam("T-X", new ArrayList<String>(), Arrays.asList("bird"),
                        Arrays.asList("bird handling"), new ArrayList<Equipment>(), "Available", 1));
        expectThrows("T11 Invalid animal category is rejected", InvalidTeamException.class,
                () -> new RescueTeam("T-X", Arrays.asList("A"), Arrays.asList("dragon"),
                        Arrays.asList("bird handling"), new ArrayList<Equipment>(), "Available", 1));
        expectThrows("T12 Invalid team status is rejected", InvalidTeamException.class,
                () -> new RescueTeam("T-X", Arrays.asList("A"), Arrays.asList("bird"),
                        Arrays.asList("bird handling"), new ArrayList<Equipment>(), "Sleeping", 1));

        System.out.println();
        System.out.println("=======================================");
        System.out.println("Passed: " + passed + "   Failed: " + failed);
        System.out.println("=======================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ===================== test cases =====================

    private static void testValidIncident() {
        try {
            RescueIncident i = birdIncident("animal carrier");
            check("T01 A valid incident is created (status Pending Assignment)",
                    i.getStatus().equals(RescueIncident.PENDING_ASSIGNMENT)
                            && i.getAnimal().getAnimalType().equals("bird"));
        } catch (Exception e) {
            check("T01 A valid incident is created (status Pending Assignment)", false);
        }
    }

    private static void testPriorityCritical() {
        try {
            PriorityCalculator calculator = new PriorityCalculator();
            RescueIncident i = birdIncident("none");   // injured bird, Galle Road, danger
            int score = calculator.calculatePriority(i);
            check("T06 Injured bird in danger on a road scores 89 = Critical",
                    score == 89 && calculator.getCategory(score).equals("Critical"));
        } catch (Exception e) {
            check("T06 Injured bird in danger on a road scores 89 = Critical", false);
        }
    }

    private static void testPriorityLow() {
        try {
            PriorityCalculator calculator = new PriorityCalculator();
            RescueIncident i = new RescueIncident("reptile", "abandoned", "Temple Garden", 1, false, "none", "077");
            int score = calculator.calculatePriority(i);
            check("T07 Abandoned reptile in a garden scores 17 = Low",
                    score == 17 && calculator.getCategory(score).equals("Low"));
        } catch (Exception e) {
            check("T07 Abandoned reptile in a garden scores 17 = Low", false);
        }
    }

    private static void testCategoryBoundaries() {
        PriorityCalculator c = new PriorityCalculator();
        check("T08 Category boundaries: 70 Critical, 50 High, 30 Medium, 29 Low",
                c.getCategory(70).equals("Critical") && c.getCategory(69).equals("High")
                        && c.getCategory(50).equals("High") && c.getCategory(49).equals("Medium")
                        && c.getCategory(30).equals("Medium") && c.getCategory(29).equals("Low"));
    }

    private static void testValidTeam() {
        try {
            RescueTeam t = birdTeam("T-01", "Available");
            check("T09 A valid team is created",
                    t.isAvailable() && t.getWorkload() == 0 && t.hasEquipment("Climbing Equipment"));
        } catch (Exception e) {
            check("T09 A valid team is created", false);
        }
    }

    // ===================== helpers =====================

    private static RescueIncident birdIncident(String special) throws Exception {
        return new RescueIncident("bird", "injured", "Galle Road Colombo", 1, true, special, "0771234567");
    }

    private static RescueTeam birdTeam(String id, String status) throws Exception {
        return new RescueTeam(id, Arrays.asList("Nimal", "Kasun"), Arrays.asList("bird"),
                Arrays.asList("bird handling", "rooftop rescue"),
                Arrays.asList(new Equipment("climbing equipment"), new Equipment("animal carrier")), status, 2);
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("--- " + title + " ---");
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }

    private static void expectThrows(String name, Class<? extends Exception> type, Check action) {
        try {
            action.run();
            check(name + " (no exception was thrown)", false);
        } catch (Exception e) {
            if (type.isInstance(e)) {
                check(name, true);
            } else {
                check(name + " (wrong exception: " + e.getClass().getSimpleName() + ": " + e.getMessage() + ")", false);
            }
        }
    }
}