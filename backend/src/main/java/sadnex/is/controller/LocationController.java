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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sadnex.is.dto.LocationRequest;
import sadnex.is.dto.LocationResponse;
import sadnex.is.dto.PageParams;
import sadnex.is.dto.PageResponse;
import sadnex.is.service.LocationService;

import java.util.Set;

@RestController
@RequestMapping("/api/locations")
public class LocationController {
    private static final Set<String> SORTABLE = Set.of("id", "x", "y", "z", "name");

    private final LocationService service;

    public LocationController(LocationService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<LocationResponse> list(@Valid PageParams pageParams,
                                               @RequestParam(required = false) String name) {
        return service.findAll(name, pageParams.toPageable(SORTABLE));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LocationResponse create(@Valid @RequestBody LocationRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public LocationResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public LocationResponse update(@PathVariable Long id, @Valid @RequestBody LocationRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
