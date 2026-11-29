package rescue.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import rescue.exceptions.DuplicateIdException;
import rescue.exceptions.FileOperationException;
import rescue.exceptions.InvalidDataException;
import rescue.exceptions.InvalidPriorityException;
import rescue.exceptions.InvalidStatusException;
import rescue.exceptions.MissingEquipmentException;
import rescue.exceptions.RecordNotFoundException;
import rescue.exceptions.RescueException;
import rescue.exceptions.TeamUnavailableException;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;

/**
 * The main controller of the system. It keeps the lists of incidents and teams
 * and carries out the use cases (report, assess, search, assign, update, report).
 *
 * Methods that change data are "synchronized" so that several threads can use
 * the manager at the same time without damaging the data.
 * The two lists are CopyOnWriteArrayLists, which are safe to read while another
 * thread is adding to them.
 */
public class IncidentManager {

    private int nextIncidentNumber;
    private final List<RescueIncident> incidents = new CopyOnWriteArrayList<>();  // 0..*
    private final List<RescueTeam> teams = new CopyOnWriteArrayList<>();          // 0..*

    private final PriorityCalculator priorityCalculator;
    private final TeamMatcher teamMatcher;
    private final FileManager fileManager;

    public IncidentManager(FileManager fileManager) {
        this.fileManager = fileManager;
        this.priorityCalculator = new PriorityCalculator();
        this.teamMatcher = new TeamMatcher(teams);
        this.nextIncidentNumber = 1;
    }

    // ===================== Use case: Report incident =====================

    /**
     * Gives the incident a unique ID, assesses its priority, records it as
     * Pending Assignment and saves it. Returns the incident ID.
     */
    public synchronized String reportIncident(RescueIncident incident) throws RescueException {
        if (incident.getIncidentId() == null || incident.getIncidentId().isEmpty()) {
            incident.setIncidentId(generateUniqueId());
        } else if (incidentExists(incident.getIncidentId())) {
            throw new DuplicateIdException("The incident ID " + incident.getIncidentId() + " is already in use.");
        }
        assessPriority(incident);                                  // included use case
        incident.setStatus(RescueIncident.PENDING_ASSIGNMENT);
        incidents.add(incident);
        saveData();
        return incident.getIncidentId();
    }

    // ===================== Use case: Assess incident priority =====================

    /** Calculates the score and category and stores them on the incident. */
    public void assessPriority(RescueIncident incident) throws InvalidPriorityException {
        int score = priorityCalculator.calculatePriority(incident);
        incident.setPriority(score, priorityCalculator.getCategory(score));
    }

    // ===================== Use case: View incident =====================

    public RescueIncident findIncident(String incidentId) throws RecordNotFoundException {
        if (incidentId != null) {
            for (RescueIncident incident : incidents) {
                if (incidentId.trim().equalsIgnoreCase(incident.getIncidentId())) {
                    return incident;
                }
            }
        }
        throw new RecordNotFoundException("No incident matches the ID '" + incidentId + "'.");
    }

    public RescueTeam findTeam(String teamId) throws RecordNotFoundException {
        if (teamId != null) {
            for (RescueTeam team : teams) {
                if (teamId.trim().equalsIgnoreCase(team.getTeamId())) {
                    return team;
                }
            }
        }
        throw new RecordNotFoundException("No rescue team matches the ID '" + teamId + "'.");
    }

    // ===================== Use case: Register rescue team =====================

    public synchronized void registerTeam(RescueTeam team) throws RescueException {
        for (RescueTeam existing : teams) {
            if (existing.getTeamId().equalsIgnoreCase(team.getTeamId())) {
                throw new DuplicateIdException("The team ID " + team.getTeamId() + " is already in use.");
            }
        }
        teams.add(team);
        saveData();
    }

    // ===================== Use case: Search available teams =====================

    public List<RescueTeam> searchAvailableTeams(RescueIncident incident) {
        return teamMatcher.findSuitableTeams(incident);
    }

    // ===================== Use case: Assign rescue team =====================

    public synchronized void assignTeam(String incidentId, String teamId) throws RescueException {
        RescueIncident incident = findIncident(incidentId);
        RescueTeam team = findTeam(teamId);

        if (!RescueIncident.PENDING_ASSIGNMENT.equals(incident.getStatus())) {
            throw new InvalidStatusException("Incident " + incident.getIncidentId()
                    + " is " + incident.getStatus() + " and cannot be assigned.");
        }
        if (!team.isAvailable() || team.getWorkload() >= team.getMaxIncidents()) {
            throw new TeamUnavailableException("Team " + team.getTeamId() + " is not available (status: "
                    + team.getStatus() + ").");
        }
        if (!team.canHandle(incident.getAnimal())) {
            throw new TeamUnavailableException("Team " + team.getTeamId() + " cannot handle "
                    + incident.getAnimal().getAnimalType() + " incidents.");
        }
        for (String item : incident.getRequiredEquipment()) {
            if (!team.hasEquipment(item)) {
                throw new MissingEquipmentException("Team " + team.getTeamId()
                        + " does not have the required equipment: " + item + ".");
            }
        }

        // keep both sides of the two-way association consistent
        incident.setAssignedTeam(team);
        team.addIncident(incident);
        incident.setStatus(RescueIncident.ASSIGNED);
        team.setStatus(RescueTeam.ASSIGNED);
        saveData();
    }

    // ===================== Use case: Update incident status =====================

    /** Allowed changes: Assigned -> In Progress -> Completed. */
    public synchronized void updateStatus(String incidentId, String newStatus) throws RescueException {
        RescueIncident incident = findIncident(incidentId);
        String requested = normaliseIncidentStatus(newStatus);
        String current = incident.getStatus();

        boolean allowed = (RescueIncident.ASSIGNED.equals(current) && RescueIncident.IN_PROGRESS.equals(requested))
                || (RescueIncident.IN_PROGRESS.equals(current) && RescueIncident.COMPLETED.equals(requested));
        if (!allowed) {
            throw new InvalidStatusException("The status of " + incident.getIncidentId() + " cannot change from "
                    + current + " to " + newStatus + ".");
        }

        incident.setStatus(requested);
        if (RescueIncident.COMPLETED.equals(requested)) {
            RescueTeam team = incident.getAssignedTeam();
            if (team != null) {
                team.removeIncident(incident);
                if (team.getWorkload() == 0) {
                    team.setStatus(RescueTeam.AVAILABLE);   // team is available again
                }
            }
        }
        saveData();
    }

    // ===================== Use case: Generate rescue report =====================

    /** Builds the report of completed and pending incidents, saves it and returns the text. */
    public synchronized String generateReport() throws RescueException {
        if (incidents.isEmpty()) {
            return "No incidents have been reported.";
        }

        List<RescueIncident> completed = new ArrayList<>();
        List<RescueIncident> pending = new ArrayList<>();
        for (RescueIncident incident : getIncidentsByPriority()) {
            if (incident.isPending()) {
                pending.add(incident);
            } else {
                completed.add(incident);
            }
        }

        StringBuilder report = new StringBuilder();
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        report.append("========== RESCUE REPORT ==========\n");
        report.append("Generated: ").append(now).append("\n\n");
        report.append("Total incidents     : ").append(incidents.size()).append("\n");
        report.append("Completed incidents : ").append(completed.size()).append("\n");
        report.append("Pending incidents   : ").append(pending.size()).append("\n\n");
        appendSection(report, "COMPLETED INCIDENTS", completed);
        appendSection(report, "PENDING INCIDENTS (most urgent first)", pending);

        String text = report.toString();
        fileManager.saveReport(text);
        return text;
    }

    private void appendSection(StringBuilder report, String title, List<RescueIncident> list) {
        report.append("--- ").append(title).append(" ---\n");
        if (list.isEmpty()) {
            report.append("(none)\n");
        }
        for (RescueIncident i : list) {
            String team = i.getAssignedTeamId().isEmpty() ? "no team" : i.getAssignedTeamId();
            report.append(String.format("%s | %-7s | %-28s | %-8s | %-18s | %s%n",
                    i.getIncidentId(), i.getAnimal().getAnimalType(), i.getLocation(),
                    i.getPriorityCategory(), i.getStatus(), team));
        }
        report.append("\n");
    }

    // ===================== File handling =====================

    /** Loads teams and incidents from the CSV files and links them together. */
    public synchronized void loadData() throws RescueException {
        List<RescueTeam> loadedTeams = fileManager.loadTeams();
        List<RescueIncident> loadedIncidents = fileManager.loadIncidents();

        int highest = 0;
        for (RescueIncident incident : loadedIncidents) {
            String teamId = incident.getAssignedTeamId();
            boolean working = RescueIncident.ASSIGNED.equals(incident.getStatus())
                    || RescueIncident.IN_PROGRESS.equals(incident.getStatus());

            if (!teamId.isEmpty()) {
                RescueTeam team = null;
                for (RescueTeam t : loadedTeams) {
                    if (t.getTeamId().equalsIgnoreCase(teamId)) {
                        team = t;
                    }
                }
                if (team == null) {
                    throw new InvalidDataException("Incident " + incident.getIncidentId()
                            + " refers to an unknown team " + teamId + ".");
                }
                incident.setAssignedTeam(team);
                if (working) {
                    team.addIncident(incident);
                }
            } else if (working) {
                throw new InvalidDataException("Incident " + incident.getIncidentId()
                        + " is " + incident.getStatus() + " but has no assigned team.");
            }

            highest = Math.max(highest, numberInId(incident.getIncidentId()));
        }

        teams.clear();
        teams.addAll(loadedTeams);
        incidents.clear();
        incidents.addAll(loadedIncidents);
        nextIncidentNumber = highest + 1;
    }

    public synchronized void saveData() throws FileOperationException {
        fileManager.saveIncidents(incidents);
        fileManager.saveTeams(teams);
    }

    // ===================== Lists =====================

    /** All incidents, most urgent first (Critical before the rest, then by score). */
    public List<RescueIncident> getIncidentsByPriority() {
        List<RescueIncident> sorted = new ArrayList<>(incidents);
        Collections.sort(sorted, new PriorityOrder());
        return sorted;
    }

    /** Incidents still waiting for a team, most urgent first. */
    public List<RescueIncident> getPendingAssignmentIncidents() {
        List<RescueIncident> pending = new ArrayList<>();
        for (RescueIncident incident : getIncidentsByPriority()) {
            if (RescueIncident.PENDING_ASSIGNMENT.equals(incident.getStatus())) {
                pending.add(incident);
            }
        }
        return pending;
    }

    public List<RescueIncident> getAllIncidents() {
        return new ArrayList<>(incidents);
    }

    public List<RescueTeam> getAllTeams() {
        return new ArrayList<>(teams);
    }

    // ===================== Private helpers =====================

    private String generateUniqueId() {
        String id;
        do {
            id = String.format("INC-%04d", nextIncidentNumber++);
        } while (incidentExists(id));
        return id;
    }

    private boolean incidentExists(String id) {
        for (RescueIncident incident : incidents) {
            if (id.equalsIgnoreCase(incident.getIncidentId())) {
                return true;
            }
        }
        return false;
    }

    private int numberInId(String id) {
        if (id != null && id.toUpperCase().startsWith("INC-")) {
            try {
                return Integer.parseInt(id.substring(4));
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    private String normaliseIncidentStatus(String status) {
        if (status != null) {
            String text = status.trim();
            if (text.equalsIgnoreCase(RescueIncident.IN_PROGRESS)) {
                return RescueIncident.IN_PROGRESS;
            } else if (text.equalsIgnoreCase(RescueIncident.COMPLETED)) {
                return RescueIncident.COMPLETED;
            }
        }
        return status;
    }

    /** Sort order: category (Critical first), then higher score first, then ID. */
    private static class PriorityOrder implements Comparator<RescueIncident> {
        @Override
        public int compare(RescueIncident a, RescueIncident b) {
            int byCategory = Integer.compare(PriorityCalculator.categoryRank(a.getPriorityCategory()),
                    PriorityCalculator.categoryRank(b.getPriorityCategory()));
            if (byCategory != 0) {
                return byCategory;
            }
            int byScore = Integer.compare(b.getPriorityScore(), a.getPriorityScore());
            if (byScore != 0) {
                return byScore;
            }
            return a.getIncidentId().compareToIgnoreCase(b.getIncidentId());
        }
    }
}