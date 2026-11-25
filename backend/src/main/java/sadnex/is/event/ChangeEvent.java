package sadnex.is.event;

public record ChangeEvent(
        EntityType entity,
        ChangeAction action,
        long id,
        Object data
) {
}
