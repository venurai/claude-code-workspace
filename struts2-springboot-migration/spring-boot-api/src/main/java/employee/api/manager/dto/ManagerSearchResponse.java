package employee.api.manager.dto;

import java.util.List;

/** Matches the `ManagerSearchResponse` schema in docs/api-contract/manager.yaml. */
public record ManagerSearchResponse(
		List<ManagerDto> managers,
		int pageNo,
		int pageCount,
		int rowCount,
		long totalRows) {
}
