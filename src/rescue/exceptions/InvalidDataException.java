package rescue.exceptions;

/** Thrown when a CSV file contains invalid data (wrong number of fields, bad numbers, unknown values and so on). */
public class InvalidDataException extends RescueException {

    public InvalidDataException(String message) {
        super(message);
    }
}