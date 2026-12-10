package employee.api.employee.repository;

import employee.api.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, Integer> {

	/**
	 * Sets emp_active only. Legacy: ManagerDao.updateManagerActive, a bulk update on the
	 * inherited `active` property. Does not touch any other column in the application.
	 * (MySQL still updates emp_update_date, ON UPDATE CURRENT_TIMESTAMP, as legacy did.)
	 */
	@Modifying(clearAutomatically = true)
	@Query("update Employee e set e.active = :active where e.id = :id")
	int updateActive(@Param("id") Integer id, @Param("active") Boolean active);
}
