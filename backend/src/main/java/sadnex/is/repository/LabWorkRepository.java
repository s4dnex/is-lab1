package sadnex.is.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import sadnex.is.entity.LabWork;

public interface LabWorkRepository extends JpaRepository<LabWork, Integer>, JpaSpecificationExecutor<LabWork> {
}
