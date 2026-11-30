package rescue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import rescue.exceptions.DuplicateIdException;
import rescue.exceptions.FileOperationException;
import rescue.exceptions.InvalidAnimalTypeException;
import rescue.exceptions.InvalidDataException;
import rescue.exceptions.InvalidPriorityException;
import rescue.exceptions.InvalidStatusException;
import rescue.exceptions.InvalidTeamException;
import rescue.exceptions.MissingEquipmentException;
import rescue.exceptions.MissingLocationException;
import rescue.exceptions.RecordNotFoundException;
import rescue.exceptions.TeamUnavailableException;
import rescue.model.Equipment;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;
import rescue.service.ConcurrencyDemo;
import rescue.service.FileManager;
import rescue.service.IncidentManager;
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

        section("Use cases: report, register, search, assign, update, report");
        testReportIncident();
        testUniqueIds();
        testRegisterDuplicateTeam();
        testSearchTeams();
        testAssignTeam();
        expectAssignUnavailable();
        expectAssignMissingEquipment();
        testStatusFlow();
        testInvalidStatusChange();
        testViewIncidentNotFound();
        testReport();
        testReportWithNoIncidents();

        section("File handling");
        testSaveAndLoad();
        testSampleDataLoads();
        testInvalidCsv();
        testDuplicateIdInCsv();
        testMissingFiles();
        testUnreadableFile();

        section("Concurrency (threads)");
        testConcurrentReports();
        testConcurrentPriorities();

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

    private static void testReportIncident() throws Exception {
        Path dir = newDir();
        IncidentManager manager = newManager(dir);
        RescueIncident incident = birdIncident("none");
        String id = manager.reportIncident(incident);
        String file = new String(Files.readAllBytes(dir.resolve("incidents.csv")), StandardCharsets.UTF_8);
        check("T13 Reporting gives ID INC-0001, priority Critical, status Pending Assignment, and saves to the file",
                id.equals("INC-0001") && incident.getPriorityCategory().equals("Critical")
                        && incident.getStatus().equals(RescueIncident.PENDING_ASSIGNMENT)
                        && file.contains("INC-0001"));
    }

    private static void testUniqueIds() throws Exception {
        IncidentManager manager = newManager(newDir());
        String a = manager.reportIncident(birdIncident("none"));
        String b = manager.reportIncident(birdIncident("none"));
        check("T14 Every incident gets a different unique ID", !a.equals(b) && b.equals("INC-0002"));
    }

    private static void testRegisterDuplicateTeam() throws Exception {
        IncidentManager manager = newManager(newDir());
        manager.registerTeam(birdTeam("T-01", "Available"));
        expectThrows("T15 Registering a team with a used ID is rejected", DuplicateIdException.class,
                () -> manager.registerTeam(birdTeam("t-01", "Available")));
    }

    private static void testSearchTeams() throws Exception {
        IncidentManager manager = newManager(newDir());
        manager.registerTeam(birdTeam("T-01", "Available"));
        manager.registerTeam(birdTeam("T-02", "Unavailable"));
        manager.registerTeam(new RescueTeam("T-03", Arrays.asList("A"), Arrays.asList("mammal"),
                Arrays.asList("mammal handling"), Arrays.asList(new Equipment("animal carrier")), "Available", 1));

        RescueIncident incident = birdIncident("climbing equipment");
        manager.reportIncident(incident);
        List<RescueTeam> found = manager.searchAvailableTeams(incident);
        check("T16 Search keeps only the available team that fits the animal (T-01 only)",
                found.size() == 1 && found.get(0).getTeamId().equals("T-01"));

        RescueIncident needsLadder = birdIncident("ladder");
        manager.reportIncident(needsLadder);
        check("T17 Search returns nothing when no team has the required equipment",
                manager.searchAvailableTeams(needsLadder).isEmpty());
    }

    private static void testAssignTeam() throws Exception {
        IncidentManager manager = newManager(newDir());
        RescueTeam team = birdTeam("T-01", "Available");
        manager.registerTeam(team);
        RescueIncident incident = birdIncident("animal carrier");
        String id = manager.reportIncident(incident);
        manager.assignTeam(id, "T-01");
        check("T18 Assigning sets incident and team to Assigned and adds to the workload",
                incident.getStatus().equals("Assigned") && team.getStatus().equals("Assigned")
                        && team.getWorkload() == 1 && incident.getAssignedTeam() == team);
    }

    private static void expectAssignUnavailable() throws Exception {
        IncidentManager manager = newManager(newDir());
        manager.registerTeam(birdTeam("T-01", "Unavailable"));
        String id = manager.reportIncident(birdIncident("none"));
        expectThrows("T19 Assigning an unavailable team is rejected", TeamUnavailableException.class,
                () -> manager.assignTeam(id, "T-01"));
    }

    private static void expectAssignMissingEquipment() throws Exception {
        IncidentManager manager = newManager(newDir());
        manager.registerTeam(birdTeam("T-01", "Available"));
        String id = manager.reportIncident(birdIncident("ladder"));
        expectThrows("T20 Assigning a team without the required equipment is rejected", MissingEquipmentException.class,
                () -> manager.assignTeam(id, "T-01"));
    }

    private static void testStatusFlow() throws Exception {
        IncidentManager manager = newManager(newDir());
        RescueTeam team = birdTeam("T-01", "Available");
        manager.registerTeam(team);
        RescueIncident incident = birdIncident("none");
        String id = manager.reportIncident(incident);
        manager.assignTeam(id, "T-01");
        manager.updateStatus(id, "In Progress");
        boolean inProgress = incident.getStatus().equals("In Progress");
        manager.updateStatus(id, "Completed");
        check("T21 Status goes Assigned > In Progress > Completed and the team is Available again",
                inProgress && incident.getStatus().equals("Completed")
                        && team.getStatus().equals("Available") && team.getWorkload() == 0);
    }

    private static void testInvalidStatusChange() throws Exception {
        IncidentManager manager = newManager(newDir());
        manager.registerTeam(birdTeam("T-01", "Available"));
        String id = manager.reportIncident(birdIncident("none"));
        expectThrows("T22 Pending Assignment straight to Completed is rejected", InvalidStatusException.class,
                () -> manager.updateStatus(id, "Completed"));
        manager.assignTeam(id, "T-01");
        expectThrows("T23 Assigned straight to Completed is rejected", InvalidStatusException.class,
                () -> manager.updateStatus(id, "Completed"));
    }

    private static void testViewIncidentNotFound() throws Exception {
        IncidentManager manager = newManager(newDir());
        expectThrows("T24 Viewing an incident that does not exist is reported", RecordNotFoundException.class,
                () -> manager.findIncident("INC-9999"));
    }

    private static void testReport() throws Exception {
        Path dir = newDir();
        IncidentManager manager = newManager(dir);
        manager.registerTeam(birdTeam("T-01", "Available"));
        String first = manager.reportIncident(birdIncident("none"));
        manager.reportIncident(birdIncident("none"));
        manager.assignTeam(first, "T-01");
        manager.updateStatus(first, "In Progress");
        manager.updateStatus(first, "Completed");
        String report = manager.generateReport();
        check("T25 The report counts 1 completed and 1 pending incident and is saved to a file",
                report.contains("Completed incidents : 1") && report.contains("Pending incidents   : 1")
                        && Files.exists(dir.resolve("rescue_report.txt")));
    }

    private static void testReportWithNoIncidents() throws Exception {
        IncidentManager manager = newManager(newDir());
        check("T26 A report with no incidents says so",
                manager.generateReport().equals("No incidents have been reported."));
    }

    private static void testSaveAndLoad() throws Exception {
        Path dir = newDir();
        IncidentManager first = newManager(dir);
        first.registerTeam(birdTeam("T-01", "Available"));
        String id = first.reportIncident(birdIncident("animal carrier"));
        first.assignTeam(id, "T-01");

        IncidentManager second = newManager(dir);
        second.loadData();
        RescueIncident loaded = second.findIncident(id);
        RescueTeam team = second.findTeam("T-01");
        String next = second.reportIncident(birdIncident("none"));
        check("T27 Data saved to the files loads back correctly (assignment, workload and next ID)",
                loaded.getStatus().equals("Assigned") && loaded.getAssignedTeam() == team
                        && team.getWorkload() == 1 && team.getStatus().equals("Assigned")
                        && next.equals("INC-0002"));
    }

    private static void testSampleDataLoads() throws Exception {
        Path dir = newDir();
        Path source = Paths.get("data");
        if (!Files.exists(source.resolve("incidents.csv"))) {
            check("T28 The supplied sample data loads (run the tests from the project folder)", false);
            return;
        }
        Files.copy(source.resolve("incidents.csv"), dir.resolve("incidents.csv"));
        Files.copy(source.resolve("teams.csv"), dir.resolve("teams.csv"));
        IncidentManager manager = newManager(dir);
        manager.loadData();
        check("T28 The supplied sample data loads (5 incidents, 5 teams, T-03 has 1 incident)",
                manager.getAllIncidents().size() == 5 && manager.getAllTeams().size() == 5
                        && manager.findTeam("T-03").getWorkload() == 1);
    }

    private static void testInvalidCsv() throws Exception {
        Path dir = newDir();
        write(dir.resolve("incidents.csv"), "incidentId,animalType\nINC-0001,bird,injured");
        IncidentManager manager = newManager(dir);
        expectThrows("T29 A CSV line with the wrong number of fields is rejected", InvalidDataException.class,
                () -> manager.loadData());

        Path dir2 = newDir();
        write(dir2.resolve("incidents.csv"), header()
                + "\nINC-0001,bird,injured,Park,abc,true,none,077,50,High,Pending Assignment,");
        IncidentManager manager2 = newManager(dir2);
        expectThrows("T30 A CSV line with a bad number is rejected", InvalidDataException.class,
                () -> manager2.loadData());
    }

    private static void testDuplicateIdInCsv() throws Exception {
        Path dir = newDir();
        String line = "INC-0001,bird,injured,Park,1,true,none,077,50,High,Pending Assignment,";
        write(dir.resolve("incidents.csv"), header() + "\n" + line + "\n" + line);
        IncidentManager manager = newManager(dir);
        expectThrows("T31 Duplicate incident IDs in the CSV file are rejected", DuplicateIdException.class,
                () -> manager.loadData());
    }

    private static void testMissingFiles() throws Exception {
        IncidentManager manager = newManager(newDir());
        manager.loadData();
        check("T32 Missing data files mean an empty system (no crash)",
                manager.getAllIncidents().isEmpty() && manager.getAllTeams().isEmpty());
    }

    private static void testUnreadableFile() throws Exception {
        Path dir = newDir();
        Files.createDirectory(dir.resolve("incidents.csv"));   // a folder where a file is expected
        IncidentManager manager = newManager(dir);
        expectThrows("T33 A file that cannot be read is reported as a file error", FileOperationException.class,
                () -> manager.loadData());
    }

    private static void testConcurrentReports() throws Exception {
        final IncidentManager manager = newManager(newDir());
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Thread t = new Thread(() -> {
                try {
                    manager.reportIncident(birdIncident("none"));
                } catch (Exception e) {
                    System.out.println("   thread error: " + e.getMessage());
                }
            });
            threads.add(t);
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
        Set<String> ids = new HashSet<>();
        for (RescueIncident incident : manager.getAllIncidents()) {
            ids.add(incident.getIncidentId());
        }
        check("T34 20 reports sent at the same time are all recorded with 20 different IDs",
                manager.getAllIncidents().size() == 20 && ids.size() == 20);
    }

    private static void testConcurrentPriorities() throws Exception {
        IncidentManager manager = newManager(newDir());
        String[] types = {"bird", "mammal", "reptile"};
        String[] conditions = {"injured", "trapped", "displaced", "abandoned"};
        for (int i = 0; i < 12; i++) {
            manager.reportIncident(new RescueIncident(types[i % 3], conditions[i % 4], "Main Road " + i,
                    (i % 5) + 1, i % 2 == 0, "none", "077"));
        }
        PriorityCalculator calculator = new PriorityCalculator();
        List<Integer> expected = new ArrayList<>();
        for (RescueIncident incident : manager.getAllIncidents()) {
            expected.add(calculator.calculatePriority(incident));
        }
        new ConcurrencyDemo(manager).assessPrioritiesConcurrently();
        boolean same = true;
        int index = 0;
        for (RescueIncident incident : manager.getAllIncidents()) {
            same = same && incident.getPriorityScore() == expected.get(index++);
        }
        check("T35 Priorities calculated concurrently give the same scores as one at a time", same);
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

    private static Path newDir() throws IOException {
        return Files.createTempDirectory("rescue-test");
    }

    private static IncidentManager newManager(Path dir) {
        return new IncidentManager(new FileManager(dir.resolve("incidents.csv").toString(),
                dir.resolve("teams.csv").toString()));
    }

    private static String header() {
        return "incidentId,animalType,condition,location,numberOfAnimals,immediateDanger,specialRequirements,"
                + "reporterContact,priorityScore,priorityCategory,status,assignedTeamId";
    }

    private static void write(Path path, String text) throws IOException {
        Files.write(path, text.getBytes(StandardCharsets.UTF_8));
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