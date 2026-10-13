package sadnex.is.exception;

/**
 * The parameters of the request could not be decoded.
 */
public class MalformedParametersException extends RuntimeException {
    public MalformedParametersException(Throwable cause) {
        super("Request parameters are not encoded correctly", cause);
    }
}
