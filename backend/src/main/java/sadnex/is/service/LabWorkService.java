package sadnex.is.service;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sadnex.is.dto.LabWorkFilter;
import sadnex.is.dto.LabWorkRequest;
import sadnex.is.dto.LabWorkResponse;
import sadnex.is.dto.PageResponse;
import sadnex.is.entity.Coordinates;
import sadnex.is.entity.Discipline;
import sadnex.is.entity.LabWork;
import sadnex.is.entity.Person;
import sadnex.is.event.ChangeAction;
import sadnex.is.event.ChangeEvent;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.InvalidFieldException;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.LabWorkMapper;
import sadnex.is.repository.CoordinatesRepository;
import sadnex.is.repository.DisciplineRepository;
import sadnex.is.repository.LabWorkRepository;
import sadnex.is.repository.PersonRepository;

import java.util.ArrayList;
import java.util.List;

@Service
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

    @Transactional(readOnly = true)
    public PageResponse<LabWorkResponse> findAll(LabWorkFilter filter, Pageable pageable) {
        Specification<LabWork> matching = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasLength(filter.name())) {
                predicates.add(cb.equal(root.get("name"), filter.name()));
            }
            if (StringUtils.hasLength(filter.description())) {
                predicates.add(cb.equal(root.get("description"), filter.description()));
            }
            if (filter.difficulty() != null) {
                predicates.add(cb.equal(root.get("difficulty"), filter.difficulty()));
            }
            if (StringUtils.hasLength(filter.disciplineName())) {
                predicates.add(cb.equal(root.join("discipline").get("name"), filter.disciplineName()));
            }
            if (StringUtils.hasLength(filter.authorName())) {
                predicates.add(cb.equal(root.join("author").get("name"), filter.authorName()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PageResponse.of(labWorkRepository.findAll(matching, pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public LabWorkResponse findById(Integer id) {
        return labWorkRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> NotFoundException.withLabWorkMessage(id));
    }

    @Transactional
    public LabWorkResponse create(LabWorkRequest request) {
        LabWork labWork = new LabWork();
        Coordinates coordinates = coordinatesRepository.findById(request.coordinatesId())
                .orElseThrow(() -> new InvalidFieldException(
                        "coordinatesId", NotFoundException.withCoordinatesMessage(request.coordinatesId()).getMessage()));
        Discipline discipline = request.disciplineId() == null ? null
                : disciplineRepository.findById(request.disciplineId())
                .orElseThrow(() -> new InvalidFieldException(
                        "disciplineId", NotFoundException.withDisciplineMessage(request.disciplineId()).getMessage()));
        Person author = personRepository.findById(request.authorId())
                .orElseThrow(() -> new InvalidFieldException(
                        "authorId", NotFoundException.withPersonMessage(request.authorId()).getMessage()));
        mapper.apply(request, coordinates, discipline, author, labWork);
        labWorkRepository.saveAndFlush(labWork);
        LabWorkResponse response = mapper.toResponse(labWork);
        events.publish(new ChangeEvent(EntityType.LABWORK, ChangeAction.CREATED, labWork.getId(), response));
        return response;
    }

    @Transactional
    public LabWorkResponse update(Integer id, LabWorkRequest request) {
        LabWork labWork = labWorkRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withLabWorkMessage(id));
        Coordinates coordinates = coordinatesRepository.findById(request.coordinatesId())
                .orElseThrow(() -> new InvalidFieldException(
                        "coordinatesId", NotFoundException.withCoordinatesMessage(request.coordinatesId()).getMessage()));
        Discipline discipline = request.disciplineId() == null ? null
                : disciplineRepository.findById(request.disciplineId())
                .orElseThrow(() -> new InvalidFieldException(
                        "disciplineId", NotFoundException.withDisciplineMessage(request.disciplineId()).getMessage()));
        Person author = personRepository.findById(request.authorId())
                .orElseThrow(() -> new InvalidFieldException(
                        "authorId", NotFoundException.withPersonMessage(request.authorId()).getMessage()));
        mapper.apply(request, coordinates, discipline, author, labWork);
        labWorkRepository.flush();
        LabWorkResponse response = mapper.toResponse(labWork);
        events.publish(new ChangeEvent(EntityType.LABWORK, ChangeAction.UPDATED, id, response));
        return response;
    }

    @Transactional
    public void delete(Integer id) {
        LabWork labWork = labWorkRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withLabWorkMessage(id));
        labWorkRepository.delete(labWork);
        labWorkRepository.flush();
        events.publish(new ChangeEvent(EntityType.LABWORK, ChangeAction.DELETED, id, null));
    }
}
