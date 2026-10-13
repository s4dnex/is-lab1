package sadnex.is.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sadnex.is.entity.Coordinates;

public interface CoordinatesRepository extends JpaRepository<Coordinates, Long> {
}
