package employee.api.manager.service;

import employee.api.employee.repository.EmployeeRepository;
import employee.api.exception.ResourceNotFoundException;
import employee.api.manager.dto.ActivationResponse;
import employee.api.manager.repository.ManagerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Activate or deactivate a manager (F2). Legacy: ManagerAction.updateManagerActive +
 * toSuccessUpdateManagerActive. Message texts keep the legacy "Manger" typo.
 */
@Service
public class ManagerActivationService {

	private final ManagerRepository managers;
	private final EmployeeRepository employees;

	public ManagerActivationService(ManagerRepository managers, EmployeeRepository employees) {
		this.managers = managers;
		this.employees = employees;
	}

	@Transactional
	public ActivationResponse updateActive(Integer id, boolean active) {
		// The 404 check is on the manager table, so an employee without a manager row is also a 404.
		if (!managers.existsById(id)) {
			throw new ResourceNotFoundException("Manager " + id + " not found");
		}
		employees.updateActive(id, active);
		String message = active
				? "Manger " + id + " has been activated successfully"
				: "Manger " + id + " has been deactivated successfully";
		return new ActivationResponse(id, active, message);
	}
}
