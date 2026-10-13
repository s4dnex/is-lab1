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
import sadnex.is.dto.DisciplineRequest;
import sadnex.is.dto.DisciplineResponse;
import sadnex.is.dto.LabWorkResponse;
import sadnex.is.dto.PageParams;
import sadnex.is.dto.PageResponse;
import sadnex.is.service.DisciplineService;
import sadnex.is.service.LabWorkOperationsService;

import java.util.Set;

@RestController
@RequestMapping("/api/disciplines")
public class DisciplineController {
    private static final Set<String> SORTABLE = Set.of("id", "name", "selfStudyHours", "labsCount");

    private final DisciplineService service;
    private final LabWorkOperationsService operations;

    public DisciplineController(DisciplineService service, LabWorkOperationsService operations) {
        this.service = service;
        this.operations = operations;
    }

    @GetMapping
    public PageResponse<DisciplineResponse> list(@Valid PageParams pageParams,
                                                 @RequestParam(required = false) String name) {
        return service.findAll(name, pageParams.toPageable(SORTABLE));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DisciplineResponse create(@Valid @RequestBody DisciplineRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public DisciplineResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public DisciplineResponse update(@PathVariable Long id, @Valid @RequestBody DisciplineRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PutMapping("/{id}/labworks/{labWorkId}")
    public LabWorkResponse addLabWork(@PathVariable Long id, @PathVariable Integer labWorkId) {
        return operations.addToDiscipline(labWorkId, id);
    }
}
