package rescue.exceptions;

/** Thrown when an incident ID or team ID is already in use. */
public class DuplicateIdException extends RescueException {

    public DuplicateIdException(String message) {
        super(message);
    }
}
