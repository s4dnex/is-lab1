package sadnex.is.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sadnex.is.dto.CoordinatesRequest;
import sadnex.is.dto.CoordinatesResponse;
import sadnex.is.dto.PageParams;
import sadnex.is.dto.PageResponse;
import sadnex.is.service.CoordinatesService;

import java.util.Set;

@RestController
@RequestMapping("/api/coordinates")
public class CoordinatesController {
    private static final Set<String> SORTABLE = Set.of("id", "x", "y");

    private final CoordinatesService service;

    public CoordinatesController(CoordinatesService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<CoordinatesResponse> list(@Valid PageParams pageParams) {
        return service.findAll(pageParams.toPageable(SORTABLE));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CoordinatesResponse create(@Valid @RequestBody CoordinatesRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public CoordinatesResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public CoordinatesResponse update(@PathVariable Long id, @Valid @RequestBody CoordinatesRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
