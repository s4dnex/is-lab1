package sadnex.is.service;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sadnex.is.dto.PageResponse;
import sadnex.is.dto.PersonFilter;
import sadnex.is.dto.PersonRequest;
import sadnex.is.dto.PersonResponse;
import sadnex.is.entity.LabWork;
import sadnex.is.entity.Location;
import sadnex.is.entity.Person;
import sadnex.is.event.ChangeAction;
import sadnex.is.event.ChangeEvent;
import sadnex.is.event.ChangeEventPublisher;
import sadnex.is.event.EntityType;
import sadnex.is.exception.InvalidFieldException;
import sadnex.is.exception.NotFoundException;
import sadnex.is.mapper.PersonMapper;
import sadnex.is.repository.LocationRepository;
import sadnex.is.repository.PersonRepository;

import java.util.ArrayList;
import java.util.List;

@Service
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

    @Transactional(readOnly = true)
    public PageResponse<PersonResponse> findAll(PersonFilter filter, Pageable pageable) {
        Specification<Person> matching = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasLength(filter.name())) {
                predicates.add(cb.equal(root.get("name"), filter.name()));
            }
            if (filter.eyeColor() != null) {
                predicates.add(cb.equal(root.get("eyeColor"), filter.eyeColor()));
            }
            if (filter.hairColor() != null) {
                predicates.add(cb.equal(root.get("hairColor"), filter.hairColor()));
            }
            if (StringUtils.hasLength(filter.locationName())) {
                predicates.add(cb.equal(root.join("location").get("name"), filter.locationName()));
            }
            if (StringUtils.hasLength(filter.passportID())) {
                predicates.add(cb.equal(root.get("passportID"), filter.passportID()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PageResponse.of(personRepository.findAll(matching, pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public PersonResponse findById(Long id) {
        return personRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> NotFoundException.withPersonMessage(id));
    }

    @Transactional
    public PersonResponse create(PersonRequest request) {
        Person person = new Person();
        Location location = request.locationId() == null ? null
                : locationRepository.findById(request.locationId())
                .orElseThrow(() -> new InvalidFieldException(
                        "locationId", NotFoundException.withLocationMessage(request.locationId()).getMessage()));
        mapper.apply(request, location, person);
        personRepository.saveAndFlush(person);
        PersonResponse response = mapper.toResponse(person);
        events.publish(new ChangeEvent(EntityType.PERSON, ChangeAction.CREATED, person.getId(), response));
        return response;
    }

    @Transactional
    public PersonResponse update(Long id, PersonRequest request) {
        Person person = personRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withPersonMessage(id));
        Location location = request.locationId() == null ? null
                : locationRepository.findById(request.locationId())
                .orElseThrow(() -> new InvalidFieldException(
                        "locationId", NotFoundException.withLocationMessage(request.locationId()).getMessage()));
        mapper.apply(request, location, person);
        personRepository.flush();
        PersonResponse response = mapper.toResponse(person);
        events.publish(new ChangeEvent(EntityType.PERSON, ChangeAction.UPDATED, id, response));
        return response;
    }

    @Transactional
    public void delete(Long id) {
        Person person = personRepository.findById(id)
                .orElseThrow(() -> NotFoundException.withPersonMessage(id));
        List<Integer> labWorkIds = person.getLabWorks().stream().map(LabWork::getId).toList();
        personRepository.delete(person);
        personRepository.flush();
        labWorkIds.forEach(labWorkId -> events.publish(
                new ChangeEvent(EntityType.LABWORK, ChangeAction.DELETED, labWorkId, null)));
        events.publish(new ChangeEvent(EntityType.PERSON, ChangeAction.DELETED, id, null));
    }
}
