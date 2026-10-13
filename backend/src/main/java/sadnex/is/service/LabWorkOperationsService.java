package sadnex.is.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sadnex.is.dto.LabWorkCountResponse;
import sadnex.is.dto.LabWorkResponse;
import sadnex.is.dto.MinimalPointSumResponse;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.LabWorkMapper;
import sadnex.is.repository.DisciplineRepository;
import sadnex.is.repository.LabWorkOperationsRepository;
import sadnex.is.repository.LabWorkRepository;
import sadnex.is.repository.PersonRepository;

@Service
@Transactional(readOnly = true)
public class LabWorkOperationsService {
    private final LabWorkOperationsRepository operations;
    private final LabWorkRepository labWorkRepository;
    private final DisciplineRepository disciplineRepository;
    private final PersonRepository personRepository;
    private final LabWorkMapper mapper;
    private final ChangeEventPublisher events;

    public LabWorkOperationsService(LabWorkOperationsRepository operations,
                                    LabWorkRepository labWorkRepository,
                                    DisciplineRepository disciplineRepository,
                                    PersonRepository personRepository,
                                    LabWorkMapper mapper,
                                    ChangeEventPublisher events) {
        this.operations = operations;
        this.labWorkRepository = labWorkRepository;
        this.disciplineRepository = disciplineRepository;
        this.personRepository = personRepository;
        this.mapper = mapper;
        this.events = events;
    }

    public MinimalPointSumResponse sumMinimalPoint() {
        return new MinimalPointSumResponse(operations.sumMinimalPoint());
    }

    public LabWorkResponse findWithMaxDescription() {
        return operations.findIdWithMaxDescription()
                .flatMap(labWorkRepository::findById)
                .map(mapper::toResponse)
                .orElseThrow(() -> new NotFoundException("No lab work has a description"));
    }

    public LabWorkCountResponse countByAuthor(Long authorId) {
        if (!personRepository.existsById(authorId)) {
            throw NotFoundException.person(authorId);
        }
        return new LabWorkCountResponse(operations.countByAuthor(authorId));
    }

    @Transactional
    public LabWorkResponse decreaseDifficulty(Integer labWorkId, int steps) {
        if (!labWorkRepository.existsById(labWorkId)) {
            throw NotFoundException.labWork(labWorkId);
        }
        
        operations.decreaseDifficulty(labWorkId, steps);
        return publishUpdated(labWorkId);
    }

    @Transactional
    public LabWorkResponse addToDiscipline(Integer labWorkId, Long disciplineId) {
        if (!labWorkRepository.existsById(labWorkId)) {
            throw NotFoundException.labWork(labWorkId);
        }

        if (!disciplineRepository.existsById(disciplineId)) {
            throw NotFoundException.discipline(disciplineId);
        }

        operations.addToDiscipline(labWorkId, disciplineId);
        return publishUpdated(labWorkId);
    }

    private LabWorkResponse publishUpdated(Integer labWorkId) {
        LabWorkResponse response = labWorkRepository.findById(labWorkId)
                .map(mapper::toResponse)
                .orElseThrow(() -> NotFoundException.labWork(labWorkId));
        events.updated(EntityType.LAB_WORK, labWorkId);
        return response;
    }
}
