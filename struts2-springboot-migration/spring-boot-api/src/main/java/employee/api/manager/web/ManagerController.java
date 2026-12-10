package employee.api.manager.web;

import employee.api.exception.InvalidRequestException;
import employee.api.manager.dto.ActivationRequest;
import employee.api.manager.dto.ActivationResponse;
import employee.api.manager.dto.ManagerSearchResponse;
import employee.api.manager.search.ManagerSearchParams;
import employee.api.manager.service.ManagerActivationService;
import employee.api.manager.service.ManagerSearchService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Manager endpoints: search (F1) and activate/deactivate (F2). Add, edit and save are not built. */
@RestController
@RequestMapping("/managers")
public class ManagerController {

	private final ManagerSearchService searchService;
	private final ManagerActivationService activationService;

	public ManagerController(ManagerSearchService searchService, ManagerActivationService activationService) {
		this.searchService = searchService;
		this.activationService = activationService;
	}

	/** Legacy: ManagerAction.searchManagers. Contract: docs/api-contract/manager.yaml. */
	@GetMapping
	public ManagerSearchResponse search(@Valid @ModelAttribute ManagerSearchParams params) {
		return searchService.search(params);
	}

	/** Legacy: ManagerAction.updateManagerActive. Contract: docs/api-contract/manager.yaml. */
	@PatchMapping("/{id}/active")
	public ActivationResponse updateActive(@PathVariable Integer id,
			@Valid @RequestBody ActivationRequest request) {
		if (!(request.active() instanceof Boolean active)) {
			throw new InvalidRequestException("active must be a JSON boolean");
		}
		return activationService.updateActive(id, active);
	}
}
