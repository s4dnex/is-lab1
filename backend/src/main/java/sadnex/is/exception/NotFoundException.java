package sadnex.is.exception;

/**
 * The requested object does not exist.
 */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException labWork(Number id) {
        return new NotFoundException("Lab work with id " + id + " not found");
    }

    public static NotFoundException coordinates(Number id) {
        return new NotFoundException("Coordinates with id " + id + " not found");
    }

    public static NotFoundException discipline(Number id) {
        return new NotFoundException("Discipline with id " + id + " not found");
    }

    public static NotFoundException person(Number id) {
        return new NotFoundException("Person with id " + id + " not found");
    }

    public static NotFoundException location(Number id) {
        return new NotFoundException("Location with id " + id + " not found");
    }
}
