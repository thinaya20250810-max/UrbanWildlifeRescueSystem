package rescue.model;

import rescue.exceptions.RescueException;
import rescue.service.IncidentManager;

/**
 * The rescue coordinator (the person who runs the rescue operation).
 * The coordinator USES the IncidentManager (association) and passes the
 * coordinator's actions on to it.
 */
public class RescueCoordinator {

    private final String coordinatorId;
    private final String name;
    private final IncidentManager incidentManager;

    public RescueCoordinator(String coordinatorId, String name, IncidentManager incidentManager) {
        this.coordinatorId = coordinatorId;
        this.name = name;
        this.incidentManager = incidentManager;
    }

    public String getCoordinatorId() {
        return coordinatorId;
    }

    public String getName() {
        return name;
    }

    /** Use case: Register rescue team. */
    public void registerTeam(RescueTeam team) throws RescueException {
        incidentManager.registerTeam(team);
    }

    /** Use case: Assign rescue team. */
    public void assignTeam(String incidentId, String teamId) throws RescueException {
        incidentManager.assignTeam(incidentId, teamId);
    }

    /** Use case: Generate rescue report. */
    public String generateReport() throws RescueException {
        return incidentManager.generateReport();
    }
}