package sadnex.is.service;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sadnex.is.dto.LocationRequest;
import sadnex.is.dto.LocationResponse;
import sadnex.is.dto.PageResponse;
import sadnex.is.entity.LabWork;
import sadnex.is.entity.Location;
import sadnex.is.entity.Person;
import sadnex.is.event.ChangeAction;
import sadnex.is.event.ChangeEvent;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.LocationMapper;
import sadnex.is.repository.LocationRepository;

import java.util.List;

@Service
public class LocationService {
    private final LocationRepository locationRepository;
    private final LocationMapper mapper;
    private final ChangeEventPublisher events;

    public LocationService(LocationRepository locationRepository,
                           LocationMapper mapper,
                           ChangeEventPublisher events) {
        this.locationRepository = locationRepository;
        this.mapper = mapper;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<LocationResponse> findAll(String name, Pageable pageable) {
        Specification<Location> matching = (root, query, cb) -> StringUtils.hasLength(name)
                ? cb.equal(root.get("name"), name)
                : cb.conjunction();
        return PageResponse.of(locationRepository.findAll(matching, pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public LocationResponse findById(Long id) {
        return locationRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> NotFoundException.withLocationMessage(id));
    }

    @Transactional
    public LocationResponse create(LocationRequest request) {
        Location location = new Location();
        mapper.apply(request, location);
        locationRepository.saveAndFlush(location);
        LocationResponse response = mapper.toResponse(location);
        events.publish(new ChangeEvent(EntityType.LOCATION, ChangeAction.CREATED, location.getId(), response));
        return response;
    }

    @Transactional
    public LocationResponse update(Long id, LocationRequest request) {
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withLocationMessage(id));
        mapper.apply(request, location);
        locationRepository.flush();
        LocationResponse response = mapper.toResponse(location);
        events.publish(new ChangeEvent(EntityType.LOCATION, ChangeAction.UPDATED, id, response));
        return response;
    }

    @Transactional
    public void delete(Long id) {
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withLocationMessage(id));
        List<Long> personIds = location.getPersons().stream().map(Person::getId).toList();
        List<Integer> labWorkIds = location.getPersons().stream()
                .flatMap(person -> person.getLabWorks().stream())
                .map(LabWork::getId)
                .toList();
        locationRepository.delete(location);
        locationRepository.flush();
        labWorkIds.forEach(labWorkId -> events.publish(
                new ChangeEvent(EntityType.LABWORK, ChangeAction.DELETED, labWorkId, null)));
        personIds.forEach(personId -> events.publish(
                new ChangeEvent(EntityType.PERSON, ChangeAction.DELETED, personId, null)));
        events.publish(new ChangeEvent(EntityType.LOCATION, ChangeAction.DELETED, id, null));
    }
}
