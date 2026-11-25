package sadnex.is.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sadnex.is.dto.CoordinatesRequest;
import sadnex.is.dto.CoordinatesResponse;
import sadnex.is.dto.PageResponse;
import sadnex.is.entity.Coordinates;
import sadnex.is.entity.LabWork;
import sadnex.is.event.ChangeAction;
import sadnex.is.event.ChangeEvent;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.CoordinatesMapper;
import sadnex.is.repository.CoordinatesRepository;

import java.util.List;

@Service
public class CoordinatesService {
    private final CoordinatesRepository coordinatesRepository;
    private final CoordinatesMapper mapper;
    private final ChangeEventPublisher events;

    public CoordinatesService(CoordinatesRepository coordinatesRepository,
                              CoordinatesMapper mapper,
                              ChangeEventPublisher events) {
        this.coordinatesRepository = coordinatesRepository;
        this.mapper = mapper;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<CoordinatesResponse> findAll(Pageable pageable) {
        return PageResponse.of(coordinatesRepository.findAll(pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public CoordinatesResponse findById(Long id) {
        return coordinatesRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> NotFoundException.withCoordinatesMessage(id));
    }

    @Transactional
    public CoordinatesResponse create(CoordinatesRequest request) {
        Coordinates coordinates = new Coordinates();
        mapper.apply(request, coordinates);
        coordinatesRepository.saveAndFlush(coordinates);
        CoordinatesResponse response = mapper.toResponse(coordinates);
        events.publish(new ChangeEvent(EntityType.COORDINATES, ChangeAction.CREATED, coordinates.getId(), response));
        return response;
    }

    @Transactional
    public CoordinatesResponse update(Long id, CoordinatesRequest request) {
        Coordinates coordinates = coordinatesRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withCoordinatesMessage(id));
        mapper.apply(request, coordinates);
        coordinatesRepository.flush();
        CoordinatesResponse response = mapper.toResponse(coordinates);
        events.publish(new ChangeEvent(EntityType.COORDINATES, ChangeAction.UPDATED, id, response));
        return response;
    }

    @Transactional
    public void delete(Long id) {
        Coordinates coordinates = coordinatesRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withCoordinatesMessage(id));
        List<Integer> labWorkIds = coordinates.getLabWorks().stream().map(LabWork::getId).toList();
        coordinatesRepository.delete(coordinates);
        coordinatesRepository.flush();
        labWorkIds.forEach(labWorkId -> events.publish(
                new ChangeEvent(EntityType.LABWORK, ChangeAction.DELETED, labWorkId, null)));
        events.publish(new ChangeEvent(EntityType.COORDINATES, ChangeAction.DELETED, id, null));
    }
}
