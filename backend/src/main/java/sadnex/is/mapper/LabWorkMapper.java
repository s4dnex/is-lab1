package sadnex.is.mapper;

import org.springframework.stereotype.Component;
import sadnex.is.dto.LabWorkRequest;
import sadnex.is.dto.LabWorkResponse;
import sadnex.is.entity.Coordinates;
import sadnex.is.entity.Discipline;
import sadnex.is.entity.LabWork;
import sadnex.is.entity.Person;

@Component
public class LabWorkMapper {
    private final CoordinatesMapper coordinatesMapper;
    private final DisciplineMapper disciplineMapper;
    private final PersonMapper personMapper;

    public LabWorkMapper(CoordinatesMapper coordinatesMapper,
                         DisciplineMapper disciplineMapper,
                         PersonMapper personMapper) {
        this.coordinatesMapper = coordinatesMapper;
        this.disciplineMapper = disciplineMapper;
        this.personMapper = personMapper;
    }

    public LabWorkResponse toResponse(LabWork labWork) {
        return new LabWorkResponse(
                labWork.getId(),
                labWork.getName(),
                coordinatesMapper.toResponse(labWork.getCoordinates()),
                labWork.getCreationDate().toInstant(),
                labWork.getDescription(),
                labWork.getDifficulty(),
                disciplineMapper.toResponse(labWork.getDiscipline()),
                labWork.getMinimalPoint(),
                personMapper.toResponse(labWork.getAuthor())
        );
    }

    public void apply(LabWorkRequest request,
                      Coordinates coordinates,
                      Discipline discipline,
                      Person author,
                      LabWork labWork) {
        labWork.setName(request.name());
        labWork.setCoordinates(coordinates);
        labWork.setDescription(request.description());
        labWork.setDifficulty(request.difficulty());
        labWork.setDiscipline(discipline);
        labWork.setMinimalPoint(request.minimalPoint());
        labWork.setAuthor(author);
    }
}
