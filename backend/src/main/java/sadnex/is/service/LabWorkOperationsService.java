package sadnex.is.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sadnex.is.dto.LabWorkCountResponse;
import sadnex.is.dto.LabWorkResponse;
import sadnex.is.dto.MinimalPointSumResponse;
import sadnex.is.event.ChangeAction;
import sadnex.is.event.ChangeEvent;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.LabWorkMapper;
import sadnex.is.repository.DisciplineRepository;
import sadnex.is.repository.LabWorkOperationsRepository;
import sadnex.is.repository.LabWorkRepository;
import sadnex.is.repository.PersonRepository;

@Service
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

    @Transactional(readOnly = true)
    public MinimalPointSumResponse sumMinimalPoint() {
        return new MinimalPointSumResponse(operations.sumMinimalPoint());
    }

    @Transactional(readOnly = true)
    public LabWorkResponse findWithMaxDescription() {
        return operations.findIdWithMaxDescription()
                .flatMap(labWorkRepository::findById)
                .map(mapper::toResponse)
                .orElseThrow(() -> new NotFoundException("No lab work has a description"));
    }

    @Transactional(readOnly = true)
    public LabWorkCountResponse countByAuthor(Long authorId) {
        if (!personRepository.existsById(authorId)) {
            throw NotFoundException.withPersonMessage(authorId);
        }
        return new LabWorkCountResponse(operations.countByAuthor(authorId));
    }

    @Transactional
    public LabWorkResponse decreaseDifficulty(Integer labWorkId, int steps) {
        if (!labWorkRepository.existsById(labWorkId)) {
            throw NotFoundException.withLabWorkMessage(labWorkId);
        }

        operations.decreaseDifficulty(labWorkId, steps);
        LabWorkResponse response = labWorkRepository.findById(labWorkId)
                .map(mapper::toResponse)
                .orElseThrow(() -> NotFoundException.withLabWorkMessage(labWorkId));
        events.publish(new ChangeEvent(EntityType.LABWORK, ChangeAction.UPDATED, labWorkId, response));
        return response;
    }

    @Transactional
    public LabWorkResponse addToDiscipline(Integer labWorkId, Long disciplineId) {
        if (!labWorkRepository.existsById(labWorkId)) {
            throw NotFoundException.withLabWorkMessage(labWorkId);
        }

        if (!disciplineRepository.existsById(disciplineId)) {
            throw NotFoundException.withDisciplineMessage(disciplineId);
        }

        operations.addToDiscipline(labWorkId, disciplineId);
        LabWorkResponse response = labWorkRepository.findById(labWorkId)
                .map(mapper::toResponse)
                .orElseThrow(() -> NotFoundException.withLabWorkMessage(labWorkId));
        events.publish(new ChangeEvent(EntityType.LABWORK, ChangeAction.UPDATED, labWorkId, response));
        return response;
    }
}
