package sadnex.is.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import sadnex.is.exception.InvalidFieldException;

import java.util.Set;

/**
 * Pagination and sorting parameters shared by all list operations.
 */
public record PageParams(
        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size,
        String sort,
        @Pattern(regexp = "asc|desc", message = "allowed values: asc, desc") String order
) {

    private static final int DEFAULT_SIZE = 10;
    private static final String DEFAULT_SORT = "id";

    /**
     * @param sortableProperties the properties the listed objects may be sorted by
     * @throws InvalidFieldException if sorting by another property is requested
     */
    public Pageable toPageable(Set<String> sortableProperties) {
        String property = sort == null || sort.isEmpty() ? DEFAULT_SORT : sort;
        if (!sortableProperties.contains(property)) {
            throw new InvalidFieldException("sort", "sorting by this column is not supported");
        }
        Sort.Direction direction = "desc".equals(order) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sorting = Sort.by(direction, property);
        if (!DEFAULT_SORT.equals(property)) {
            // Rows with equal values keep a stable order between pages.
            sorting = sorting.and(Sort.by(DEFAULT_SORT));
        }
        return PageRequest.of(page == null ? 0 : page, size == null ? DEFAULT_SIZE : size, sorting);
    }
}
