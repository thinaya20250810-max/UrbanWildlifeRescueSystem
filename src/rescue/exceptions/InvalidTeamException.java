package rescue.exceptions;

/** Thrown when rescue team information is invalid (missing members, invalid animal category, invalid status and so on). */
public class InvalidTeamException extends RescueException {

    public InvalidTeamException(String message) {
        super(message);
    }
}