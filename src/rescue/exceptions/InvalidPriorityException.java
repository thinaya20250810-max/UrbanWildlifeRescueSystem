package rescue.exceptions;

/** Thrown when the information needed to work out a priority is invalid (for example an invalid condition or fewer than one animal). */
public class InvalidPriorityException extends RescueException {

    public InvalidPriorityException(String message) {
        super(message);
    }
}