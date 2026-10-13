package sadnex.is.mapper;

import org.springframework.stereotype.Component;
import sadnex.is.dto.LocationRequest;
import sadnex.is.dto.LocationResponse;
import sadnex.is.entity.Location;

@Component
public class LocationMapper {
    public LocationResponse toResponse(Location location) {
        if (location == null) {
            return null;
        }
        return new LocationResponse(
                location.getId(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getName()
        );
    }

    public void apply(LocationRequest request, Location location) {
        location.setX(request.x());
        location.setY(request.y());
        location.setZ(request.z());
        location.setName(request.name());
    }
}
