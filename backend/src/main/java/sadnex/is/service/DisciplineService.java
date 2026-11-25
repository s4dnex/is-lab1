package sadnex.is.service;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sadnex.is.dto.DisciplineRequest;
import sadnex.is.dto.DisciplineResponse;
import sadnex.is.dto.PageResponse;
import sadnex.is.entity.Discipline;
import sadnex.is.entity.LabWork;
import sadnex.is.event.ChangeAction;
import sadnex.is.event.ChangeEvent;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.DisciplineMapper;
import sadnex.is.repository.DisciplineRepository;

import java.util.List;

@Service
public class DisciplineService {
    private final DisciplineRepository disciplineRepository;
    private final DisciplineMapper mapper;
    private final ChangeEventPublisher events;

    public DisciplineService(DisciplineRepository disciplineRepository,
                             DisciplineMapper mapper,
                             ChangeEventPublisher events) {
        this.disciplineRepository = disciplineRepository;
        this.mapper = mapper;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<DisciplineResponse> findAll(String name, Pageable pageable) {
        Specification<Discipline> matching = (root, query, cb) -> StringUtils.hasLength(name)
                ? cb.equal(root.get("name"), name)
                : cb.conjunction();
        return PageResponse.of(disciplineRepository.findAll(matching, pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public DisciplineResponse findById(Long id) {
        return disciplineRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> NotFoundException.withDisciplineMessage(id));
    }

    @Transactional
    public DisciplineResponse create(DisciplineRequest request) {
        Discipline discipline = new Discipline();
        mapper.apply(request, discipline);
        disciplineRepository.saveAndFlush(discipline);
        DisciplineResponse response = mapper.toResponse(discipline);
        events.publish(new ChangeEvent(EntityType.DISCIPLINE, ChangeAction.CREATED, discipline.getId(), response));
        return response;
    }

    @Transactional
    public DisciplineResponse update(Long id, DisciplineRequest request) {
        Discipline discipline = disciplineRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withDisciplineMessage(id));
        mapper.apply(request, discipline);
        disciplineRepository.flush();
        DisciplineResponse response = mapper.toResponse(discipline);
        events.publish(new ChangeEvent(EntityType.DISCIPLINE, ChangeAction.UPDATED, id, response));
        return response;
    }

    @Transactional
    public void delete(Long id) {
        Discipline discipline = disciplineRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withDisciplineMessage(id));
        List<Integer> labWorkIds = discipline.getLabWorks().stream().map(LabWork::getId).toList();
        disciplineRepository.delete(discipline);
        disciplineRepository.flush();
        labWorkIds.forEach(labWorkId -> events.publish(
                new ChangeEvent(EntityType.LABWORK, ChangeAction.DELETED, labWorkId, null)));
        events.publish(new ChangeEvent(EntityType.DISCIPLINE, ChangeAction.DELETED, id, null));
    }
}
