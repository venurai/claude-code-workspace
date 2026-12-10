package employee.api.manager.dto;

import employee.api.employee.entity.Employee;
import employee.api.manager.entity.Manager;
import java.time.LocalDateTime;

/**
 * Matches the `Manager` schema in docs/api-contract/manager.yaml.
 * creationDate comes from mngr_creation_date (the manager's own column), not emp_creation_date.
 */
public record ManagerDto(
		Integer id,
		Integer cpr,
		String name,
		Short age,
		String email,
		String gender,
		Integer mobile,
		Double salary,
		Integer degree,
		Double allowance,
		Boolean active,
		AddressDto address,
		LocalDateTime creationDate,
		String creationUser,
		LocalDateTime updateDate,
		String updateUser) {

	public static ManagerDto from(Manager m) {
		Employee e = m.getEmployee();
		return new ManagerDto(
				m.getId(),
				e.getCpr(),
				e.getName(),
				e.getAge(),
				e.getEmail(),
				e.getGender(),
				e.getMobile(),
				e.getSalary(),
				m.getDegree(),
				m.getAllowance(),
				e.getActive(),
				AddressDto.from(e.getAddress()),
				m.getCreationDate(),
				m.getCreationUser(),
				m.getUpdateDate(),
				m.getUpdateUser());
	}
}
