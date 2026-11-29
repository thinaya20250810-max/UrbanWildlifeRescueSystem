package rescue.exceptions;

/** Thrown when a team that is unavailable (or cannot handle the animal) is chosen for an assignment. */
public class TeamUnavailableException extends RescueException {

    public TeamUnavailableException(String message) {
        super(message);
    }
}