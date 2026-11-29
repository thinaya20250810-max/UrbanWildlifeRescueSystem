package rescue.exceptions;

/** Thrown when a team without the required equipment is chosen for an assignment. */
public class MissingEquipmentException extends RescueException {

    public MissingEquipmentException(String message) {
        super(message);
    }
}