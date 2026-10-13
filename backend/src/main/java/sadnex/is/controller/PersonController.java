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
import sadnex.is.dto.LabWorkCountResponse;
import sadnex.is.dto.PageParams;
import sadnex.is.dto.PageResponse;
import sadnex.is.dto.PersonFilter;
import sadnex.is.dto.PersonRequest;
import sadnex.is.dto.PersonResponse;
import sadnex.is.service.LabWorkOperationsService;
import sadnex.is.service.PersonService;

import java.util.Set;

@RestController
@RequestMapping("/api/persons")
public class PersonController {
    private static final Set<String> SORTABLE = Set.of(
            "id", "name", "eyeColor", "hairColor", "location.name", "birthday", "weight", "passportID");

    private final PersonService service;
    private final LabWorkOperationsService operations;

    public PersonController(PersonService service, LabWorkOperationsService operations) {
        this.service = service;
        this.operations = operations;
    }

    @GetMapping
    public PageResponse<PersonResponse> list(@Valid PageParams pageParams, PersonFilter filter) {
        return service.findAll(filter, pageParams.toPageable(SORTABLE));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PersonResponse create(@Valid @RequestBody PersonRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public PersonResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public PersonResponse update(@PathVariable Long id, @Valid @RequestBody PersonRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/{id}/labworks/count")
    public LabWorkCountResponse countLabWorks(@PathVariable Long id) {
        return operations.countByAuthor(id);
    }
}
