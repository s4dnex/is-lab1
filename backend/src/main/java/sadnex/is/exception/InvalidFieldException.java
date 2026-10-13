package sadnex.is.exception;

/**
 * A single request field or parameter has a value that cannot be accepted,
 * e.g. it refers to an object that does not exist.
 */
public class InvalidFieldException extends RuntimeException {
    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
