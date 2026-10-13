package sadnex.is.exception;

/**
 * The operation cannot be applied to the object in its current state.
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
