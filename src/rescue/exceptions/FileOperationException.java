package rescue.exceptions;

/** Thrown when a file cannot be read or written (wraps the underlying IOException). */
public class FileOperationException extends RescueException {

    public FileOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}