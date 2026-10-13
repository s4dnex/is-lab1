package sadnex.is.dto;

import sadnex.is.entity.Color;

/**
 * Exact-match filter for persons; {@code null} and empty values are not applied.
 */
public record PersonFilter(
        String name,
        Color eyeColor,
        Color hairColor,
        String locationName,
        String passportID
) {
}
