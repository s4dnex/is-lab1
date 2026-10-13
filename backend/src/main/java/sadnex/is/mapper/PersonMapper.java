package sadnex.is.mapper;

import org.springframework.stereotype.Component;
import sadnex.is.dto.PersonRequest;
import sadnex.is.dto.PersonResponse;
import sadnex.is.entity.Location;
import sadnex.is.entity.Person;

@Component
public class PersonMapper {
    private final LocationMapper locationMapper;

    public PersonMapper(LocationMapper locationMapper) {
        this.locationMapper = locationMapper;
    }

    public PersonResponse toResponse(Person person) {
        return new PersonResponse(
                person.getId(),
                person.getName(),
                person.getEyeColor(),
                person.getHairColor(),
                locationMapper.toResponse(person.getLocation()),
                person.getBirthday(),
                person.getWeight(),
                person.getPassportID()
        );
    }

    public void apply(PersonRequest request, Location location, Person person) {
        person.setName(request.name());
        person.setEyeColor(request.eyeColor());
        person.setHairColor(request.hairColor());
        person.setLocation(location);
        person.setBirthday(request.birthday());
        person.setWeight(request.weight());
        person.setPassportID(request.passportID());
    }
}
