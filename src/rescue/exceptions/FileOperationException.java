package rescue.exceptions;

// Thrown when a file cannot be read or written
public class FileOperationException extends RescueException {

    public FileOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}