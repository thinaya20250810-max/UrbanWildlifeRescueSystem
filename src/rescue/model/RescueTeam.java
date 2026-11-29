package rescue.model;

import java.util.ArrayList;
import java.util.List;

import rescue.exceptions.InvalidTeamException;

/**
 * A rescue team.
 *
 * AGGREGATION: a team has Equipment objects (equipment can exist without the team).
 * ASSOCIATION: a team is linked to 0..* incidents (two-way link with RescueIncident).
 * ENCAPSULATION: all attributes are private; lists are copied before they are returned.
 */
public class RescueTeam {

    // Team statuses
    public static final String AVAILABLE = "Available";
    public static final String ASSIGNED = "Assigned";
    public static final String UNAVAILABLE = "Unavailable";

    private static final String[] VALID_CATEGORIES = {"bird", "mammal", "reptile"};

    private final String teamId;
    private final List<String> teamMembers;
    private final List<String> animalCategories;
    private final List<String> rescueSkills;
    private String status;
    private final int maxIncidents;

    private final List<Equipment> equipment;                               // aggregation (0..*)
    private final List<RescueIncident> assignedIncidents = new ArrayList<>(); // association (0..*)

    /** Creates a team. All the information is validated, so an invalid team can never exist. */
    public RescueTeam(String teamId, List<String> teamMembers, List<String> animalCategories,
                      List<String> rescueSkills, List<Equipment> equipment,
                      String status, int maxIncidents) throws InvalidTeamException {

        if (teamId == null || teamId.trim().isEmpty()) {
            throw new InvalidTeamException("The team ID is missing.");
        }
        if (teamMembers == null || teamMembers.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId + " must have at least one team member.");
        }
        if (animalCategories == null || animalCategories.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId + " must handle at least one animal category.");
        }
        List<String> categories = new ArrayList<>();
        for (String category : animalCategories) {
            String lower = category.trim().toLowerCase();
            if (!isValidCategory(lower)) {
                throw new InvalidTeamException("Invalid animal category '" + category
                        + "' for team " + teamId + ". Use bird, mammal or reptile.");
            }
            categories.add(lower);
        }
        if (rescueSkills == null || rescueSkills.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId + " must have at least one rescue skill.");
        }
        String normalisedStatus = normaliseStatus(status);
        if (normalisedStatus == null) {
            throw new InvalidTeamException("Invalid status '" + status + "' for team " + teamId
                    + ". Use Available, Assigned or Unavailable.");
        }
        if (maxIncidents < 1) {
            throw new InvalidTeamException("The maximum number of incidents for team " + teamId
                    + " must be at least 1.");
        }

        this.teamId = teamId.trim();
        this.teamMembers = new ArrayList<>(teamMembers);
        this.animalCategories = categories;
        this.rescueSkills = new ArrayList<>();
        for (String skill : rescueSkills) {
            this.rescueSkills.add(skill.trim().toLowerCase());
        }
        this.equipment = (equipment == null) ? new ArrayList<Equipment>() : new ArrayList<>(equipment);
        this.status = normalisedStatus;
        this.maxIncidents = maxIncidents;
    }

    // ----- helper methods -----

    public static boolean isValidCategory(String category) {
        for (String valid : VALID_CATEGORIES) {
            if (valid.equals(category)) {
                return true;
            }
        }
        return false;
    }

    /** Returns the correctly written status, or null when the text is not a valid status. */
    public static String normaliseStatus(String status) {
        if (status == null) {
            return null;
        }
        String text = status.trim();
        if (text.equalsIgnoreCase(AVAILABLE)) {
            return AVAILABLE;
        } else if (text.equalsIgnoreCase(ASSIGNED)) {
            return ASSIGNED;
        } else if (text.equalsIgnoreCase(UNAVAILABLE)) {
            return UNAVAILABLE;
        }
        return null;
    }

    // ----- behaviour -----

    public boolean isAvailable() {
        return AVAILABLE.equals(status);
    }

    /** True when the team covers the animal's category and has the skill needed to handle it. */
    public boolean canHandle(Animal animal) {
        return animalCategories.contains(animal.getAnimalType())
                && rescueSkills.contains(animal.getRequiredSkill());
    }

    /** True when the team owns equipment with the given name. */
    public boolean hasEquipment(String equipmentName) {
        for (Equipment item : equipment) {
            if (item.hasName(equipmentName)) {
                return true;
            }
        }
        return false;
    }

    public void addIncident(RescueIncident incident) {
        if (!assignedIncidents.contains(incident)) {
            assignedIncidents.add(incident);
        }
    }

    public void removeIncident(RescueIncident incident) {
        assignedIncidents.remove(incident);
    }

    /** The number of incidents the team is currently working on. */
    public int getWorkload() {
        return assignedIncidents.size();
    }

    // ----- getters and setters -----

    public String getTeamId() {
        return teamId;
    }

    public List<String> getTeamMembers() {
        return new ArrayList<>(teamMembers);
    }

    public List<String> getAnimalCategories() {
        return new ArrayList<>(animalCategories);
    }

    public List<String> getRescueSkills() {
        return new ArrayList<>(rescueSkills);
    }

    public List<Equipment> getEquipment() {
        return new ArrayList<>(equipment);
    }

    public List<RescueIncident> getAssignedIncidents() {
        return new ArrayList<>(assignedIncidents);
    }

    public int getMaxIncidents() {
        return maxIncidents;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        String normalised = normaliseStatus(status);
        if (normalised == null) {
            throw new IllegalArgumentException("Invalid team status: " + status);
        }
        this.status = normalised;
    }

    @Override
    public String toString() {
        return teamId + " | " + String.join("/", animalCategories) + " | " + status
                + " | workload " + getWorkload() + "/" + maxIncidents;
    }
}