package rescue.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import rescue.model.RescueIncident;
import rescue.model.RescueTeam;

/**
 * Finds the rescue teams that are suitable for an incident.
 *
 * A team is suitable when it is Available, can handle the animal (category and
 * skill), owns ALL the equipment the incident needs, and is not at its maximum
 * workload. Suitable teams are ranked from best to worst.
 */
public class TeamMatcher {

    private final List<RescueTeam> teams;   // association with 0..* RescueTeam

    public TeamMatcher(List<RescueTeam> teams) {
        this.teams = teams;
    }

    public List<RescueTeam> findSuitableTeams(final RescueIncident incident) {
        List<RescueTeam> suitable = new ArrayList<>();

        for (RescueTeam team : teams) {
            if (team.isAvailable()                                  // select available teams
                    && team.canHandle(incident.getAnimal())         // animal type and skills
                    && hasAllEquipment(team, incident)              // required equipment
                    && team.getWorkload() < team.getMaxIncidents()) { // not at full workload
                suitable.add(team);
            }
        }

        // rank: highest score first, then team ID
        Collections.sort(suitable, new Comparator<RescueTeam>() {
            @Override
            public int compare(RescueTeam a, RescueTeam b) {
                int byScore = Integer.compare(scoreTeam(b, incident), scoreTeam(a, incident));
                if (byScore != 0) {
                    return byScore;
                }
                return a.getTeamId().compareToIgnoreCase(b.getTeamId());
            }
        });
        return suitable;
    }

    /** How suitable a team is: spare capacity, specialisation and equipment all add points. */
    public int scoreTeam(RescueTeam team, RescueIncident incident) {
        int score = 50;
        score += (team.getMaxIncidents() - team.getWorkload()) * 5;
        if (team.getAnimalCategories().size() == 1) {
            score += 20;                                // a specialist team
        }
        score += team.getEquipment().size() * 2;
        return score;
    }

    private boolean hasAllEquipment(RescueTeam team, RescueIncident incident) {
        for (String item : incident.getRequiredEquipment()) {
            if (!team.hasEquipment(item)) {
                return false;
            }
        }
        return true;
    }
}