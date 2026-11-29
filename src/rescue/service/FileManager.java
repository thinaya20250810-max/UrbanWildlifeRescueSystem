package rescue.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import rescue.exceptions.DuplicateIdException;
import rescue.exceptions.FileOperationException;
import rescue.exceptions.InvalidAnimalTypeException;
import rescue.exceptions.InvalidDataException;
import rescue.exceptions.InvalidPriorityException;
import rescue.exceptions.InvalidTeamException;
import rescue.exceptions.MissingLocationException;
import rescue.exceptions.RescueException;
import rescue.model.Equipment;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;

/**
 * Loads and saves everything to CSV / text files.
 *
 * incidents.csv columns:
 *   incidentId,animalType,condition,location,numberOfAnimals,immediateDanger,
 *   specialRequirements,reporterContact,priorityScore,priorityCategory,status,assignedTeamId
 * teams.csv columns:
 *   teamId,teamMembers,animalCategories,rescueSkills,equipment,status,maxIncidents
 * (lists inside one column are separated with a semicolon ";")
 */
public class FileManager {

    private static final String INCIDENT_HEADER = "incidentId,animalType,condition,location,numberOfAnimals,"
            + "immediateDanger,specialRequirements,reporterContact,priorityScore,priorityCategory,"
            + "status,assignedTeamId";
    private static final String TEAM_HEADER = "teamId,teamMembers,animalCategories,rescueSkills,"
            + "equipment,status,maxIncidents";

    private static final int INCIDENT_FIELDS = 12;
    private static final int TEAM_FIELDS = 7;

    private final String incidentFile;
    private final String teamFile;

    public FileManager(String incidentFile, String teamFile) {
        this.incidentFile = incidentFile;
        this.teamFile = teamFile;
    }

    // ===================== LOADING =====================

    /** Loads the incidents. A file that does not exist yet means "no incidents". */
    public List<RescueIncident> loadIncidents() throws RescueException {
        List<RescueIncident> incidents = new ArrayList<>();
        List<String> lines = readLines(incidentFile);
        Set<String> usedIds = new HashSet<>();

        for (int i = 1; i < lines.size(); i++) {          // line 0 is the header
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            String where = "Line " + (i + 1) + " of " + incidentFile + ": ";
            String[] f = line.split(",", -1);
            if (f.length != INCIDENT_FIELDS) {
                throw new InvalidDataException(where + "expected " + INCIDENT_FIELDS
                        + " fields but found " + f.length + ".");
            }

            String id = f[0].trim();
            if (id.isEmpty()) {
                throw new InvalidDataException(where + "the incident ID is missing.");
            }
            if (!usedIds.add(id.toLowerCase())) {
                throw new DuplicateIdException(where + "duplicate incident ID " + id + ".");
            }
            String category = f[9].trim();
            String status = f[10].trim();
            if (!PriorityCalculator.isValidCategory(category)) {
                throw new InvalidDataException(where + "invalid priority category '" + category + "'.");
            }
            if (!RescueIncident.isValidStatus(status)) {
                throw new InvalidDataException(where + "invalid status '" + status + "'.");
            }

            try {
                int count = Integer.parseInt(f[4].trim());
                boolean danger = parseBoolean(f[5].trim(), where);
                int score = Integer.parseInt(f[8].trim());
                incidents.add(new RescueIncident(id, f[1], f[2], f[3], count, danger,
                        f[6], f[7], score, category, status, f[11]));
            } catch (NumberFormatException e) {
                throw new InvalidDataException(where + "a number was expected but the text is not a number.");
            } catch (InvalidAnimalTypeException | InvalidPriorityException | MissingLocationException e) {
                throw new InvalidDataException(where + e.getMessage());
            }
        }
        return incidents;
    }

    /** Loads the rescue teams. A file that does not exist yet means "no teams". */
    public List<RescueTeam> loadTeams() throws RescueException {
        List<RescueTeam> teams = new ArrayList<>();
        List<String> lines = readLines(teamFile);
        Set<String> usedIds = new HashSet<>();

        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            String where = "Line " + (i + 1) + " of " + teamFile + ": ";
            String[] f = line.split(",", -1);
            if (f.length != TEAM_FIELDS) {
                throw new InvalidDataException(where + "expected " + TEAM_FIELDS
                        + " fields but found " + f.length + ".");
            }

            String id = f[0].trim();
            if (!id.isEmpty() && !usedIds.add(id.toLowerCase())) {
                throw new DuplicateIdException(where + "duplicate team ID " + id + ".");
            }

            try {
                List<Equipment> equipment = new ArrayList<>();
                for (String name : splitList(f[4])) {
                    equipment.add(new Equipment(name));
                }
                int max = Integer.parseInt(f[6].trim());
                teams.add(new RescueTeam(id, splitList(f[1]), splitList(f[2]), splitList(f[3]),
                        equipment, f[5], max));
            } catch (NumberFormatException e) {
                throw new InvalidDataException(where + "the maximum incidents is not a number.");
            } catch (InvalidTeamException e) {
                throw new InvalidDataException(where + e.getMessage());
            }
        }
        return teams;
    }

    // ===================== SAVING =====================

    public void saveIncidents(List<RescueIncident> incidents) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (RescueIncident i : incidents) {
            lines.add(String.join(",",
                    safe(i.getIncidentId()),
                    i.getAnimal().getAnimalType(),
                    i.getCondition(),
                    safe(i.getLocation()),
                    String.valueOf(i.getNumberOfAnimals()),
                    String.valueOf(i.isImmediateDanger()),
                    safe(i.getSpecialRequirements()),
                    safe(i.getReporterContact()),
                    String.valueOf(i.getPriorityScore()),
                    i.getPriorityCategory(),
                    i.getStatus(),
                    safe(i.getAssignedTeamId())));
        }
        writeLines(incidentFile, lines);
    }

    public void saveTeams(List<RescueTeam> teams) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam t : teams) {
            List<String> equipmentNames = new ArrayList<>();
            for (Equipment e : t.getEquipment()) {
                equipmentNames.add(e.getEquipmentName());
            }
            lines.add(String.join(",",
                    safe(t.getTeamId()),
                    safe(String.join(";", t.getTeamMembers())),
                    String.join(";", t.getAnimalCategories()),
                    safe(String.join(";", t.getRescueSkills())),
                    safe(String.join(";", equipmentNames)),
                    t.getStatus(),
                    String.valueOf(t.getMaxIncidents())));
        }
        writeLines(teamFile, lines);
    }

    /** Saves the text of the rescue report next to the incident file. */
    public void saveReport(String reportText) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        for (String line : reportText.split("\\R")) {
            lines.add(line);
        }
        writeLines(getReportFilePath(), lines);
    }

    public String getReportFilePath() {
        return Paths.get(incidentFile).resolveSibling("rescue_report.txt").toString();
    }

    // ===================== HELPERS =====================

    private List<String> readLines(String fileName) throws FileOperationException {
        Path path = Paths.get(fileName);
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        try {
            return Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FileOperationException("Could not read the file " + fileName + ": " + e.getMessage(), e);
        }
    }

    private void writeLines(String fileName, List<String> lines) throws FileOperationException {
        Path path = Paths.get(fileName);
        try {
            Path folder = path.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.write(path, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FileOperationException("Could not write the file " + fileName + ": " + e.getMessage(), e);
        }
    }

    private boolean parseBoolean(String text, String where) throws InvalidDataException {
        if (text.equalsIgnoreCase("true")) {
            return true;
        } else if (text.equalsIgnoreCase("false")) {
            return false;
        }
        throw new InvalidDataException(where + "expected true or false but found '" + text + "'.");
    }

    private List<String> splitList(String text) {
        List<String> items = new ArrayList<>();
        for (String item : text.split(";")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                items.add(trimmed);
            }
        }
        return items;
    }

    /** Commas would break the CSV format, so they are replaced by spaces. */
    private String safe(String text) {
        return text == null ? "" : text.replace(",", " ");
    }
}