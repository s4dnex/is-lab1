package sadnex.is.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sadnex.is.dto.CoordinatesRequest;
import sadnex.is.dto.CoordinatesResponse;
import sadnex.is.dto.PageResponse;
import sadnex.is.entity.Coordinates;
import sadnex.is.entity.LabWork;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.CoordinatesMapper;
import sadnex.is.repository.CoordinatesRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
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

    public PageResponse<CoordinatesResponse> findAll(Pageable pageable) {
        return PageResponse.of(coordinatesRepository.findAll(pageable), mapper::toResponse);
    }

    public CoordinatesResponse findById(Long id) {
        return mapper.toResponse(getCoordinates(id));
    }

    @Transactional
    public CoordinatesResponse create(CoordinatesRequest request) {
        Coordinates coordinates = new Coordinates();
        mapper.apply(request, coordinates);
        coordinatesRepository.saveAndFlush(coordinates);
        events.created(EntityType.COORDINATES, coordinates.getId());
        return mapper.toResponse(coordinates);
    }

    @Transactional
    public CoordinatesResponse update(Long id, CoordinatesRequest request) {
        Coordinates coordinates = getCoordinates(id);
        mapper.apply(request, coordinates);
        coordinatesRepository.flush();
        events.updated(EntityType.COORDINATES, id);
        return mapper.toResponse(coordinates);
    }
    
    @Transactional
    public void delete(Long id) {
        Coordinates coordinates = getCoordinates(id);
        List<Integer> labWorkIds = coordinates.getLabWorks().stream().map(LabWork::getId).toList();
        coordinatesRepository.delete(coordinates);
        coordinatesRepository.flush();
        events.deleted(EntityType.LAB_WORK, labWorkIds);
        events.deleted(EntityType.COORDINATES, id);
    }

    private Coordinates getCoordinates(Long id) {
        return coordinatesRepository.findById(id).orElseThrow(() -> NotFoundException.coordinates(id));
    }
}
