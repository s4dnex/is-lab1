package sadnex.is.exception;

public class MalformedParametersException extends RuntimeException {
    public MalformedParametersException(Throwable cause) {
        super("Request parameters are not encoded correctly", cause);
    }
}
