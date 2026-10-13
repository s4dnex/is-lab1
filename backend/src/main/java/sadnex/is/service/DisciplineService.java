package sadnex.is.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sadnex.is.dto.DisciplineRequest;
import sadnex.is.dto.DisciplineResponse;
import sadnex.is.dto.PageResponse;
import sadnex.is.entity.Discipline;
import sadnex.is.entity.LabWork;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.DisciplineMapper;
import sadnex.is.repository.DisciplineRepository;
import sadnex.is.repository.Specifications;

import java.util.List;

@Service
@Transactional(readOnly = true)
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

    public PageResponse<DisciplineResponse> findAll(String name, Pageable pageable) {
        return PageResponse.of(
                disciplineRepository.findAll(Specifications.disciplinesNamed(name), pageable),
                mapper::toResponse);
    }

    public DisciplineResponse findById(Long id) {
        return mapper.toResponse(getDiscipline(id));
    }

    @Transactional
    public DisciplineResponse create(DisciplineRequest request) {
        Discipline discipline = new Discipline();
        mapper.apply(request, discipline);
        disciplineRepository.saveAndFlush(discipline);
        events.created(EntityType.DISCIPLINE, discipline.getId());
        return mapper.toResponse(discipline);
    }

    @Transactional
    public DisciplineResponse update(Long id, DisciplineRequest request) {
        Discipline discipline = getDiscipline(id);
        mapper.apply(request, discipline);
        disciplineRepository.flush();
        events.updated(EntityType.DISCIPLINE, id);
        return mapper.toResponse(discipline);
    }
    
    @Transactional
    public void delete(Long id) {
        Discipline discipline = getDiscipline(id);
        List<Integer> labWorkIds = discipline.getLabWorks().stream().map(LabWork::getId).toList();
        disciplineRepository.delete(discipline);
        disciplineRepository.flush();
        events.deleted(EntityType.LAB_WORK, labWorkIds);
        events.deleted(EntityType.DISCIPLINE, id);
    }

    private Discipline getDiscipline(Long id) {
        return disciplineRepository.findById(id).orElseThrow(() -> NotFoundException.discipline(id));
    }
}
