package sadnex.is.mapper;

import org.springframework.stereotype.Component;
import sadnex.is.dto.DisciplineRequest;
import sadnex.is.dto.DisciplineResponse;
import sadnex.is.entity.Discipline;

@Component
public class DisciplineMapper {
    public DisciplineResponse toResponse(Discipline discipline) {
        if (discipline == null) {
            return null;
        }
        return new DisciplineResponse(
                discipline.getId(),
                discipline.getName(),
                discipline.getSelfStudyHours(),
                discipline.getLabsCount()
        );
    }

    public void apply(DisciplineRequest request, Discipline discipline) {
        discipline.setName(request.name());
        discipline.setSelfStudyHours(request.selfStudyHours());
        discipline.setLabsCount(request.labsCount());
    }
}
