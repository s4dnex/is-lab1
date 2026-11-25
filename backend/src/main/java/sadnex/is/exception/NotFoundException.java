package sadnex.is.exception;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException withLabWorkMessage(Number id) {
        return new NotFoundException("Lab work with id " + id + " not found");
    }

    public static NotFoundException withCoordinatesMessage(Number id) {
        return new NotFoundException("Coordinates with id " + id + " not found");
    }

    public static NotFoundException withDisciplineMessage(Number id) {
        return new NotFoundException("Discipline with id " + id + " not found");
    }

    public static NotFoundException withPersonMessage(Number id) {
        return new NotFoundException("Person with id " + id + " not found");
    }

    public static NotFoundException withLocationMessage(Number id) {
        return new NotFoundException("Location with id " + id + " not found");
    }
}
