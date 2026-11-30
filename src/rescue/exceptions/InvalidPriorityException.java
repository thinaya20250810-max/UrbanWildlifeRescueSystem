package rescue.exceptions;

// Thrown when the information needed to  work out a priority is invalid
public class InvalidPriorityException extends RescueException {

    public InvalidPriorityException(String message) {
        super(message);
    }
}
