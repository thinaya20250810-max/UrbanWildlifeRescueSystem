package rescue.exceptions;

// used when animal is not bird, mammal or reptile
public class InvalidAnimalTypeException extends RescueException {

    public InvalidAnimalTypeException(String message) {
        super(message);
    }
}