package rescue.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import rescue.exceptions.RescueException;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;

/**
 * Demonstrates concurrent processing with threads (as required by the brief):
 *   a) processing multiple incoming rescue reports at the same time
 *   b) calculating incident priorities concurrently
 *   c) searching for suitable rescue teams for several pending incidents at once
 */
public class ConcurrencyDemo {

    private final IncidentManager manager;

    public ConcurrencyDemo(IncidentManager manager) {
        this.manager = manager;
    }

    // ---------- a) several reports processed at the same time ----------

    public List<String> processMultipleReports() {
        String[][] sampleReports = {
                {"bird", "injured", "Galle Road Colombo 03", "1", "true", "animal carrier", "0771110001"},
                {"mammal", "trapped", "Drain near Union Place", "2", "false", "none", "0771110002"},
                {"reptile", "displaced", "Garden in Nugegoda", "1", "false", "none", "0771110003"},
                {"bird", "trapped", "Rooftop of Liberty Plaza", "1", "false", "climbing equipment", "0771110004"},
                {"mammal", "abandoned", "Park in Kandy", "3", "false", "animal carrier", "0771110005"}
        };

        List<String> results = Collections.synchronizedList(new ArrayList<String>());
        List<Thread> threads = new ArrayList<>();
        for (String[] details : sampleReports) {
            ReportTask task = new ReportTask(manager, details, results);
            threads.add(task);
            task.start();
        }
        waitFor(threads);
        return results;
    }

    // ---------- b) priorities calculated concurrently ----------

    public List<String> assessPrioritiesConcurrently() {
        List<String> results = Collections.synchronizedList(new ArrayList<String>());
        List<Thread> threads = new ArrayList<>();
        for (RescueIncident incident : manager.getAllIncidents()) {
            PriorityTask task = new PriorityTask(manager, incident, results);
            threads.add(task);
            task.start();
        }
        waitFor(threads);
        return results;
    }

    // ---------- c) team searches for several pending incidents at once ----------

    public Map<String, List<RescueTeam>> searchTeamsForPendingIncidents() {
        Map<String, List<RescueTeam>> results =
                Collections.synchronizedMap(new TreeMap<String, List<RescueTeam>>());
        List<Thread> threads = new ArrayList<>();
        for (RescueIncident incident : manager.getPendingAssignmentIncidents()) {
            SearchTask task = new SearchTask(manager, incident, results);
            threads.add(task);
            task.start();
        }
        waitFor(threads);
        return results;
    }

    private void waitFor(List<Thread> threads) {
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    // ===================== the threads =====================

    /** Reports one incident. */
    private static class ReportTask extends Thread {
        private final IncidentManager manager;
        private final String[] d;
        private final List<String> results;

        ReportTask(IncidentManager manager, String[] details, List<String> results) {
            this.manager = manager;
            this.d = details;
            this.results = results;
        }

        @Override
        public void run() {
            try {
                RescueIncident incident = new RescueIncident(d[0], d[1], d[2], Integer.parseInt(d[3]),
                        Boolean.parseBoolean(d[4]), d[5], d[6]);
                String id = manager.reportIncident(incident);
                results.add(id + " reported: " + d[0] + ", " + d[1] + ", " + d[2]
                        + " -> " + incident.getPriorityCategory());
            } catch (RescueException e) {
                results.add("Report failed (" + d[2] + "): " + e.getMessage());
            }
        }
    }

    /** Recalculates the priority of one incident. */
    private static class PriorityTask extends Thread {
        private final IncidentManager manager;
        private final RescueIncident incident;
        private final List<String> results;

        PriorityTask(IncidentManager manager, RescueIncident incident, List<String> results) {
            this.manager = manager;
            this.incident = incident;
            this.results = results;
        }

        @Override
        public void run() {
            try {
                manager.assessPriority(incident);
                results.add(incident.getIncidentId() + " -> " + incident.getPriorityCategory()
                        + " (score " + incident.getPriorityScore() + ")");
            } catch (RescueException e) {
                results.add(incident.getIncidentId() + " could not be assessed: " + e.getMessage());
            }
        }
    }

    /** Searches suitable teams for one incident. */
    private static class SearchTask extends Thread {
        private final IncidentManager manager;
        private final RescueIncident incident;
        private final Map<String, List<RescueTeam>> results;

        SearchTask(IncidentManager manager, RescueIncident incident, Map<String, List<RescueTeam>> results) {
            this.manager = manager;
            this.incident = incident;
            this.results = results;
        }

        @Override
        public void run() {
            results.put(incident.getIncidentId(), manager.searchAvailableTeams(incident));
        }
    }
}