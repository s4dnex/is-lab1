package sadnex.is.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sadnex.is.dto.PageResponse;
import sadnex.is.dto.PersonFilter;
import sadnex.is.dto.PersonRequest;
import sadnex.is.dto.PersonResponse;
import sadnex.is.entity.LabWork;
import sadnex.is.entity.Location;
import sadnex.is.entity.Person;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.InvalidFieldException;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.PersonMapper;
import sadnex.is.repository.LocationRepository;
import sadnex.is.repository.PersonRepository;
import sadnex.is.repository.Specifications;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PersonService {
    private final PersonRepository personRepository;
    private final LocationRepository locationRepository;
    private final PersonMapper mapper;
    private final ChangeEventPublisher events;

    public PersonService(PersonRepository personRepository,
                         LocationRepository locationRepository,
                         PersonMapper mapper,
                         ChangeEventPublisher events) {
        this.personRepository = personRepository;
        this.locationRepository = locationRepository;
        this.mapper = mapper;
        this.events = events;
    }

    public PageResponse<PersonResponse> findAll(PersonFilter filter, Pageable pageable) {
        return PageResponse.of(
                personRepository.findAll(Specifications.persons(filter), pageable),
                mapper::toResponse);
    }

    public PersonResponse findById(Long id) {
        return mapper.toResponse(getPerson(id));
    }

    @Transactional
    public PersonResponse create(PersonRequest request) {
        Person person = new Person();
        mapper.apply(request, resolveLocation(request.locationId()), person);
        personRepository.saveAndFlush(person);
        events.created(EntityType.PERSON, person.getId());
        return mapper.toResponse(person);
    }

    @Transactional
    public PersonResponse update(Long id, PersonRequest request) {
        Person person = getPerson(id);
        mapper.apply(request, resolveLocation(request.locationId()), person);
        personRepository.flush();
        events.updated(EntityType.PERSON, id);
        return mapper.toResponse(person);
    }
    
    @Transactional
    public void delete(Long id) {
        Person person = getPerson(id);
        List<Integer> labWorkIds = person.getLabWorks().stream().map(LabWork::getId).toList();
        personRepository.delete(person);
        personRepository.flush();
        events.deleted(EntityType.LAB_WORK, labWorkIds);
        events.deleted(EntityType.PERSON, id);
    }

    private Person getPerson(Long id) {
        return personRepository.findById(id).orElseThrow(() -> NotFoundException.person(id));
    }

    private Location resolveLocation(Long locationId) {
        if (locationId == null) {
            return null;
        }
        return locationRepository.findById(locationId).orElseThrow(() -> new InvalidFieldException(
                "locationId", NotFoundException.location(locationId).getMessage()));
    }
}
