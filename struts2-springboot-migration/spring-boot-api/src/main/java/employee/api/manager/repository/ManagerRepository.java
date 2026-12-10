package employee.api.manager.repository;

import employee.api.manager.entity.Manager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ManagerRepository extends JpaRepository<Manager, Integer>, JpaSpecificationExecutor<Manager> {

	/** Loads the employee and address with the manager, so the DTO mapping needs no extra queries. */
	@Override
	@EntityGraph(attributePaths = { "employee", "employee.address" })
	Page<Manager> findAll(Specification<Manager> spec, Pageable pageable);
}
