package sadnex.is.mapper;

import org.springframework.stereotype.Component;
import sadnex.is.dto.CoordinatesRequest;
import sadnex.is.dto.CoordinatesResponse;
import sadnex.is.entity.Coordinates;

@Component
public class CoordinatesMapper {
    public CoordinatesResponse toResponse(Coordinates coordinates) {
        return new CoordinatesResponse(coordinates.getId(), coordinates.getX(), coordinates.getY());
    }

    public void apply(CoordinatesRequest request, Coordinates coordinates) {
        coordinates.setX(request.x());
        coordinates.setY(request.y());
    }
}
