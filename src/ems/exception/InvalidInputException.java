package ems.exception;

/** Unchecked exception thrown when a field fails validation. */
public class InvalidInputException extends RuntimeException {
    public InvalidInputException(String message) {
        super(message);
    }
}
