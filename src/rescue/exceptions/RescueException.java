package rescue.exceptions;

/**
 * Base class for every checked exception in the Urban Wildlife Rescue
 * Coordination System. All the specific exceptions extend this class
 * (inheritance), so the application can catch them all in one place.
 */
public class RescueException extends Exception {

    public RescueException(String message) {
        super(message);
    }

    public RescueException(String message, Throwable cause) {
        super(message, cause);
    }
}
