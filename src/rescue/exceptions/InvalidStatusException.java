package rescue.exceptions;

/** Thrown when a status change is not allowed (for example Assigned straight to Completed). */
public class InvalidStatusException extends RescueException {

    public InvalidStatusException(String message) {
        super(message);
    }
}
