package sadnex.is.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sadnex.is.dto.LabWorkFilter;
import sadnex.is.dto.LabWorkRequest;
import sadnex.is.dto.LabWorkResponse;
import sadnex.is.dto.PageResponse;
import sadnex.is.entity.Coordinates;
import sadnex.is.entity.Discipline;
import sadnex.is.entity.LabWork;
import sadnex.is.entity.Person;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.InvalidFieldException;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.LabWorkMapper;
import sadnex.is.repository.CoordinatesRepository;
import sadnex.is.repository.DisciplineRepository;
import sadnex.is.repository.LabWorkRepository;
import sadnex.is.repository.PersonRepository;
import sadnex.is.repository.Specifications;

@Service
@Transactional(readOnly = true)
public class LabWorkService {
    private final LabWorkRepository labWorkRepository;
    private final CoordinatesRepository coordinatesRepository;
    private final DisciplineRepository disciplineRepository;
    private final PersonRepository personRepository;
    private final LabWorkMapper mapper;
    private final ChangeEventPublisher events;

    public LabWorkService(LabWorkRepository labWorkRepository,
                          CoordinatesRepository coordinatesRepository,
                          DisciplineRepository disciplineRepository,
                          PersonRepository personRepository,
                          LabWorkMapper mapper,
                          ChangeEventPublisher events) {
        this.labWorkRepository = labWorkRepository;
        this.coordinatesRepository = coordinatesRepository;
        this.disciplineRepository = disciplineRepository;
        this.personRepository = personRepository;
        this.mapper = mapper;
        this.events = events;
    }

    public PageResponse<LabWorkResponse> findAll(LabWorkFilter filter, Pageable pageable) {
        return PageResponse.of(
                labWorkRepository.findAll(Specifications.labWorks(filter), pageable),
                mapper::toResponse);
    }

    public LabWorkResponse findById(Integer id) {
        return mapper.toResponse(getLabWork(id));
    }

    @Transactional
    public LabWorkResponse create(LabWorkRequest request) {
        LabWork labWork = new LabWork();
        applyRequest(request, labWork);
        labWorkRepository.saveAndFlush(labWork);
        events.created(EntityType.LAB_WORK, labWork.getId());
        return mapper.toResponse(labWork);
    }

    @Transactional
    public LabWorkResponse update(Integer id, LabWorkRequest request) {
        LabWork labWork = getLabWork(id);
        applyRequest(request, labWork);
        labWorkRepository.flush();
        events.updated(EntityType.LAB_WORK, id);
        return mapper.toResponse(labWork);
    }

    @Transactional
    public void delete(Integer id) {
        labWorkRepository.delete(getLabWork(id));
        labWorkRepository.flush();
        events.deleted(EntityType.LAB_WORK, id);
    }

    private LabWork getLabWork(Integer id) {
        return labWorkRepository.findById(id).orElseThrow(() -> NotFoundException.labWork(id));
    }

    private void applyRequest(LabWorkRequest request, LabWork labWork) {
        Coordinates coordinates = coordinatesRepository.findById(request.coordinatesId())
                .orElseThrow(() -> new InvalidFieldException(
                        "coordinatesId", NotFoundException.coordinates(request.coordinatesId()).getMessage()));
        Discipline discipline = request.disciplineId() == null ? null
                : disciplineRepository.findById(request.disciplineId())
                .orElseThrow(() -> new InvalidFieldException(
                        "disciplineId", NotFoundException.discipline(request.disciplineId()).getMessage()));
        Person author = personRepository.findById(request.authorId())
                .orElseThrow(() -> new InvalidFieldException(
                        "authorId", NotFoundException.person(request.authorId()).getMessage()));
        mapper.apply(request, coordinates, discipline, author, labWork);
    }
}
