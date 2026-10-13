package sadnex.is.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sadnex.is.dto.DecreaseDifficultyRequest;
import sadnex.is.dto.LabWorkFilter;
import sadnex.is.dto.LabWorkRequest;
import sadnex.is.dto.LabWorkResponse;
import sadnex.is.dto.MinimalPointSumResponse;
import sadnex.is.dto.PageParams;
import sadnex.is.dto.PageResponse;
import sadnex.is.service.LabWorkOperationsService;
import sadnex.is.service.LabWorkService;

import java.util.Set;

@RestController
@RequestMapping("/api/labworks")
public class LabWorkController {
    private static final Set<String> SORTABLE = Set.of(
            "id", "name", "coordinates.x", "coordinates.y", "creationDate", "description",
            "difficulty", "discipline.name", "minimalPoint", "author.name");

    private final LabWorkService service;
    private final LabWorkOperationsService operations;

    public LabWorkController(LabWorkService service, LabWorkOperationsService operations) {
        this.service = service;
        this.operations = operations;
    }

    @GetMapping
    public PageResponse<LabWorkResponse> list(@Valid PageParams pageParams, LabWorkFilter filter) {
        return service.findAll(filter, pageParams.toPageable(SORTABLE));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LabWorkResponse create(@Valid @RequestBody LabWorkRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public LabWorkResponse get(@PathVariable Integer id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public LabWorkResponse update(@PathVariable Integer id, @Valid @RequestBody LabWorkRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }

    @PatchMapping("/{id}/difficulty")
    public LabWorkResponse decreaseDifficulty(@PathVariable Integer id,
                                              @Valid @RequestBody DecreaseDifficultyRequest request) {
        return operations.decreaseDifficulty(id, request.steps());
    }

    @GetMapping("/minimal-point-sum")
    public MinimalPointSumResponse sumMinimalPoint() {
        return operations.sumMinimalPoint();
    }

    @GetMapping("/max-description")
    public LabWorkResponse findWithMaxDescription() {
        return operations.findWithMaxDescription();
    }
}
