package employee.api.manager.search;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Raw query parameters of GET /managers. Filters arrive as strings and are parsed by
 * ManagerFilter, so the "0" and blank rules in the contract apply uniformly.
 * Paging is validated here (x-new 400 for out-of-range values).
 */
public record ManagerSearchParams(
		String id,
		String cpr,
		String name,
		String age,
		String email,
		String gender,
		String mobile,
		String salary,
		String addressId,
		String addressBuilding,
		String addressRoad,
		String addressBlock,
		String addressCity,
		String addressActive,
		String degree,
		String allowance,
		String active,
		@Min(1) Integer pageNo,
		@Min(1) @Max(20) Integer rowCount) {
}
