package rescue.exceptions;

/** Thrown when the animal type is not one of bird, mammal or reptile. */
public class InvalidAnimalTypeException extends RescueException {

    public InvalidAnimalTypeException(String message) {
        super(message);
    }
}