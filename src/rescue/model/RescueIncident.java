package rescue.model;

import java.util.ArrayList;
import java.util.List;

import rescue.exceptions.InvalidAnimalTypeException;
import rescue.exceptions.InvalidPriorityException;
import rescue.exceptions.MissingLocationException;

/**
 * A reported animal rescue incident.
 *
 * ENCAPSULATION: every attribute is private and is reached through methods.
 * COMPOSITION: the Animal is created inside the incident and belongs to it.
 * ASSOCIATION: an incident is assigned to 0..1 RescueTeam (two-way link).
 */
public class RescueIncident {

    // Incident statuses
    public static final String PENDING_ASSIGNMENT = "Pending Assignment";
    public static final String ASSIGNED = "Assigned";
    public static final String IN_PROGRESS = "In Progress";
    public static final String COMPLETED = "Completed";

    public static final String NOT_ASSESSED = "Not assessed";

    private static final String[] VALID_CONDITIONS = {"injured", "trapped", "displaced", "abandoned"};
    private static final String[] VALID_STATUSES = {PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED};

    private String incidentId;
    private final String condition;
    private final String location;
    private final int numberOfAnimals;
    private final boolean immediateDanger;
    private final String specialRequirements;
    private final String reporterContact;
    private int priorityScore;
    private String priorityCategory;
    private String status;

    private final Animal animal;          // composition (1)
    private RescueTeam assignedTeam;      // association (0..1)
    private String assignedTeamId = "";   // remembered while loading from the CSV file

    /**
     * Creates a NEW incident (no ID yet, not assessed yet, status Pending Assignment).
     * The details are validated here, so an invalid incident can never exist.
     */
    public RescueIncident(String animalType, String condition, String location,
                          int numberOfAnimals, boolean immediateDanger,
                          String specialRequirements, String reporterContact)
            throws InvalidAnimalTypeException, InvalidPriorityException, MissingLocationException {

        this.animal = createAnimal(animalType);

        String cleanLocation = clean(location);
        if (cleanLocation.isEmpty()) {
            throw new MissingLocationException("The location is missing. Please give the approximate location.");
        }

        String cleanCondition = condition == null ? "" : condition.trim().toLowerCase();
        if (!isValidCondition(cleanCondition)) {
            throw new InvalidPriorityException("Invalid condition '" + condition
                    + "'. Use injured, trapped, displaced or abandoned.");
        }
        if (numberOfAnimals < 1) {
            throw new InvalidPriorityException("The number of animals must be at least 1.");
        }

        String requirements = specialRequirements == null ? "" : specialRequirements.replace(",", ";").trim();
        if (requirements.isEmpty()) {
            requirements = "none";
        }
        String contact = clean(reporterContact);
        if (contact.isEmpty()) {
            contact = "not provided";
        }

        this.condition = cleanCondition;
        this.location = cleanLocation;
        this.numberOfAnimals = numberOfAnimals;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = requirements;
        this.reporterContact = contact;
        this.priorityScore = 0;
        this.priorityCategory = NOT_ASSESSED;
        this.status = PENDING_ASSIGNMENT;
    }

    /** Creates an incident that already exists (used when loading from the CSV file). */
    public RescueIncident(String incidentId, String animalType, String condition, String location,
                          int numberOfAnimals, boolean immediateDanger, String specialRequirements,
                          String reporterContact, int priorityScore, String priorityCategory,
                          String status, String assignedTeamId)
            throws InvalidAnimalTypeException, InvalidPriorityException, MissingLocationException {
        this(animalType, condition, location, numberOfAnimals, immediateDanger,
                specialRequirements, reporterContact);
        this.incidentId = incidentId;
        this.priorityScore = priorityScore;
        this.priorityCategory = priorityCategory;
        this.status = status;
        this.assignedTeamId = assignedTeamId == null ? "" : assignedTeamId.trim();
    }

    // ----- helper methods -----

    private static Animal createAnimal(String animalType) throws InvalidAnimalTypeException {
        String type = animalType == null ? "" : animalType.trim().toLowerCase();
        if (type.equals("bird")) {
            return new Bird();
        } else if (type.equals("mammal")) {
            return new Mammal();
        } else if (type.equals("reptile")) {
            return new Reptile();
        }
        throw new InvalidAnimalTypeException("Invalid animal type '" + animalType
                + "'. Use bird, mammal or reptile.");
    }

    /** Removes commas and line breaks so the text is safe to store in a CSV file. */
    private static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replace(",", " ").replace("\n", " ").replace("\r", " ").trim();
    }

    public static boolean isValidCondition(String condition) {
        for (String valid : VALID_CONDITIONS) {
            if (valid.equals(condition)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidStatus(String status) {
        for (String valid : VALID_STATUSES) {
            if (valid.equals(status)) {
                return true;
            }
        }
        return false;
    }

    // ----- getters and setters -----

    public String getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(String incidentId) {
        this.incidentId = incidentId;
    }

    public Animal getAnimal() {
        return animal;
    }

    public String getCondition() {
        return condition;
    }

    public String getLocation() {
        return location;
    }

    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public String getSpecialRequirements() {
        return specialRequirements;
    }

    public String getReporterContact() {
        return reporterContact;
    }

    public int getPriorityScore() {
        return priorityScore;
    }

    public String getPriorityCategory() {
        return priorityCategory;
    }

    public void setPriority(int priorityScore, String priorityCategory) {
        this.priorityScore = priorityScore;
        this.priorityCategory = priorityCategory;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    /** True while the incident is not yet Completed. */
    public boolean isPending() {
        return !COMPLETED.equals(status);
    }

    public RescueTeam getAssignedTeam() {
        return assignedTeam;
    }

    public void setAssignedTeam(RescueTeam team) {
        this.assignedTeam = team;
        this.assignedTeamId = (team == null) ? "" : team.getTeamId();
    }

    /** The ID of the assigned team, or an empty text when no team is assigned. */
    public String getAssignedTeamId() {
        return (assignedTeam != null) ? assignedTeam.getTeamId() : assignedTeamId;
    }

    /** The equipment items the reporter asked for (for example "climbing equipment"). */
    public List<String> getRequiredEquipment() {
        List<String> items = new ArrayList<>();
        if (!specialRequirements.equalsIgnoreCase("none")) {
            for (String item : specialRequirements.split(";")) {
                String trimmed = item.trim();
                if (!trimmed.isEmpty()) {
                    items.add(trimmed);
                }
            }
        }
        return items;
    }

    /** A multi-line description of the incident (used when viewing an incident). */
    public String describe() {
        StringBuilder text = new StringBuilder();
        text.append(String.format("Incident ID          : %s%n", incidentId));
        text.append(String.format("Animal type          : %s%n", animal.getAnimalType()));
        text.append(String.format("Condition            : %s%n", condition));
        text.append(String.format("Location             : %s%n", location));
        text.append(String.format("Number of animals    : %d%n", numberOfAnimals));
        text.append(String.format("Immediate danger     : %s%n", immediateDanger ? "Yes" : "No"));
        text.append(String.format("Special requirements : %s%n", specialRequirements.replace(";", ",")));
        text.append(String.format("Reporter contact     : %s%n", reporterContact));
        text.append(String.format("Priority             : %s (score %d)%n", priorityCategory, priorityScore));
        text.append(String.format("Status               : %s%n", status));
        String team = getAssignedTeamId();
        text.append(String.format("Assigned team        : %s", team.isEmpty() ? "none" : team));
        return text.toString();
    }

    @Override
    public String toString() {
        return incidentId + " | " + animal.getAnimalType() + " | " + condition + " | " + location
                + " | " + priorityCategory + " | " + status;
    }
}