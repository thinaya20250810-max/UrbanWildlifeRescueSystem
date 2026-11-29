package rescue.exceptions;

/** Thrown when an incident or team cannot be found. */
public class RecordNotFoundException extends RescueException {

    public RecordNotFoundException(String message) {
        super(message);
    }
}