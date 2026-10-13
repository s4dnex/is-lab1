package sadnex.is.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sadnex.is.dto.LocationRequest;
import sadnex.is.dto.LocationResponse;
import sadnex.is.dto.PageResponse;
import sadnex.is.entity.LabWork;
import sadnex.is.entity.Location;
import sadnex.is.entity.Person;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.LocationMapper;
import sadnex.is.repository.LocationRepository;
import sadnex.is.repository.Specifications;

import java.util.List;

@Service
@Transactional(readOnly = true)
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

    public PageResponse<LocationResponse> findAll(String name, Pageable pageable) {
        return PageResponse.of(
                locationRepository.findAll(Specifications.locationsNamed(name), pageable),
                mapper::toResponse);
    }

    public LocationResponse findById(Long id) {
        return mapper.toResponse(getLocation(id));
    }

    @Transactional
    public LocationResponse create(LocationRequest request) {
        Location location = new Location();
        mapper.apply(request, location);
        locationRepository.saveAndFlush(location);
        events.created(EntityType.LOCATION, location.getId());
        return mapper.toResponse(location);
    }

    @Transactional
    public LocationResponse update(Long id, LocationRequest request) {
        Location location = getLocation(id);
        mapper.apply(request, location);
        locationRepository.flush();
        events.updated(EntityType.LOCATION, id);
        return mapper.toResponse(location);
    }
    
    @Transactional
    public void delete(Long id) {
        Location location = getLocation(id);
        List<Long> personIds = location.getPersons().stream().map(Person::getId).toList();
        List<Integer> labWorkIds = location.getPersons().stream()
                .flatMap(person -> person.getLabWorks().stream())
                .map(LabWork::getId)
                .toList();
        locationRepository.delete(location);
        locationRepository.flush();
        events.deleted(EntityType.LAB_WORK, labWorkIds);
        events.deleted(EntityType.PERSON, personIds);
        events.deleted(EntityType.LOCATION, id);
    }

    private Location getLocation(Long id) {
        return locationRepository.findById(id).orElseThrow(() -> NotFoundException.location(id));
    }
}
