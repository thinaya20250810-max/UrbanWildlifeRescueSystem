package rescue.exceptions;

/** Thrown when an incident is reported without a location. */
public class MissingLocationException extends RescueException {

    public MissingLocationException(String message) {
        super(message);
    }
}
