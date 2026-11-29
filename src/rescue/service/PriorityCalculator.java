package rescue.service;

import rescue.exceptions.InvalidPriorityException;
import rescue.model.RescueIncident;

/**
 * Works out how urgent an incident is.
 *
 * The score is the sum of three factors:
 *   1. animal condition (plus the animal's urgency weight)   max 35
 *   2. immediate danger                                      max 40
 *   3. number of animals and location / environment risk     max 30
 *
 * The three factors are calculated at the SAME TIME in three threads
 * (this is the fork / join in the "Assess incident priority" activity diagram).
 *
 * Categories: Critical (70+), High (50-69), Medium (30-49), Low (below 30).
 */
public class PriorityCalculator {

    public static final String CRITICAL = "Critical";
    public static final String HIGH = "High";
    public static final String MEDIUM = "Medium";
    public static final String LOW = "Low";

    private static final int CRITICAL_FROM = 70;
    private static final int HIGH_FROM = 50;
    private static final int MEDIUM_FROM = 30;

    private static final int FACTOR_CONDITION = 0;
    private static final int FACTOR_DANGER = 1;
    private static final int FACTOR_COUNT_AND_LOCATION = 2;

    private static final String[] RISKY_LOCATION_WORDS = {
            "road", "highway", "motorway", "junction", "traffic", "railway", "bridge",
            "rooftop", "roof", "river", "canal", "drain", "construction"
    };

    /** Calculates the total priority score (the three factors run in parallel threads). */
    public int calculatePriority(RescueIncident incident) throws InvalidPriorityException {
        checkIncident(incident);

        ScoreTask conditionTask = new ScoreTask(incident, FACTOR_CONDITION);
        ScoreTask dangerTask = new ScoreTask(incident, FACTOR_DANGER);
        ScoreTask countTask = new ScoreTask(incident, FACTOR_COUNT_AND_LOCATION);

        conditionTask.start();   // fork
        dangerTask.start();
        countTask.start();

        try {
            conditionTask.join(); // join: wait for all three to finish
            dangerTask.join();
            countTask.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InvalidPriorityException("The priority calculation was interrupted.");
        }
        return conditionTask.getResult() + dangerTask.getResult() + countTask.getResult();
    }

    /** Condition points plus the animal's urgency weight (polymorphism: depends on the animal subclass). */
    public int scoreCondition(RescueIncident incident) {
        int points;
        switch (incident.getCondition()) {
            case "injured":
                points = 30;
                break;
            case "trapped":
                points = 25;
                break;
            case "displaced":
                points = 15;
                break;
            default:               // abandoned
                points = 10;
                break;
        }
        return points + incident.getAnimal().getUrgencyWeight();
    }

    /** 40 points when there is immediate danger, otherwise 0. */
    public int scoreDanger(RescueIncident incident) {
        return incident.isImmediateDanger() ? 40 : 0;
    }

    /** 4 points per animal (up to 5 animals) plus 10 points for a risky location. */
    public int scoreCountAndLocation(RescueIncident incident) {
        int countPoints = Math.min(incident.getNumberOfAnimals(), 5) * 4;
        int locationPoints = isRiskyLocation(incident.getLocation()) ? 10 : 0;
        return countPoints + locationPoints;
    }

    /** Turns a score into Critical, High, Medium or Low. */
    public String getCategory(int score) {
        if (score >= CRITICAL_FROM) {
            return CRITICAL;
        } else if (score >= HIGH_FROM) {
            return HIGH;
        } else if (score >= MEDIUM_FROM) {
            return MEDIUM;
        }
        return LOW;
    }

    public static boolean isValidCategory(String category) {
        return CRITICAL.equals(category) || HIGH.equals(category) || MEDIUM.equals(category)
                || LOW.equals(category) || RescueIncident.NOT_ASSESSED.equals(category);
    }

    /** Position of a category when sorting (0 = most urgent). */
    public static int categoryRank(String category) {
        if (CRITICAL.equals(category)) {
            return 0;
        } else if (HIGH.equals(category)) {
            return 1;
        } else if (MEDIUM.equals(category)) {
            return 2;
        } else if (LOW.equals(category)) {
            return 3;
        }
        return 4;
    }

    private boolean isRiskyLocation(String location) {
        String lower = location.toLowerCase();
        for (String word : RISKY_LOCATION_WORDS) {
            if (lower.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private void checkIncident(RescueIncident incident) throws InvalidPriorityException {
        if (incident == null) {
            throw new InvalidPriorityException("There is no incident to assess.");
        }
        if (!RescueIncident.isValidCondition(incident.getCondition())) {
            throw new InvalidPriorityException("Invalid condition '" + incident.getCondition() + "'.");
        }
        if (incident.getNumberOfAnimals() < 1) {
            throw new InvalidPriorityException("The number of animals must be at least 1.");
        }
    }

    /** One thread that works out ONE of the three score factors. */
    private class ScoreTask extends Thread {

        private final RescueIncident incident;
        private final int factor;
        private int result;

        ScoreTask(RescueIncident incident, int factor) {
            this.incident = incident;
            this.factor = factor;
        }

        @Override
        public void run() {
            if (factor == FACTOR_CONDITION) {
                result = scoreCondition(incident);
            } else if (factor == FACTOR_DANGER) {
                result = scoreDanger(incident);
            } else {
                result = scoreCountAndLocation(incident);
            }
        }

        int getResult() {
            return result;
        }
    }
}