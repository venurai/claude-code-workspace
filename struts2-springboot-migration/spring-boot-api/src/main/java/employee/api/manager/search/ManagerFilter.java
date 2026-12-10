package employee.api.manager.search;

/**
 * Parsed search filters. A null field means "no filter". Each field is an equality
 * condition on the column named in docs/api-contract/manager.yaml.
 */
public record ManagerFilter(
		Integer id,
		Integer cpr,
		String name,
		Short age,
		String email,
		String gender,
		Integer mobile,
		Double salary,
		Integer addressId,
		Integer addressBuilding,
		Integer addressRoad,
		Integer addressBlock,
		String addressCity,
		Boolean addressActive,
		Integer degree,
		Double allowance,
		Boolean active) {

	public static ManagerFilter from(ManagerSearchParams p) {
		return new ManagerFilter(
				SearchValues.integer(p.id(), "id"),
				SearchValues.integer(p.cpr(), "cpr"),
				SearchValues.text(p.name()),
				SearchValues.shortValue(p.age(), "age"),
				SearchValues.text(p.email()),
				SearchValues.text(p.gender()),
				SearchValues.integer(p.mobile(), "mobile"),
				SearchValues.decimal(p.salary(), "salary"),
				SearchValues.integer(p.addressId(), "addressId"),
				SearchValues.integer(p.addressBuilding(), "addressBuilding"),
				SearchValues.integer(p.addressRoad(), "addressRoad"),
				SearchValues.integer(p.addressBlock(), "addressBlock"),
				SearchValues.text(p.addressCity()),
				SearchValues.bool(p.addressActive(), "addressActive"),
				SearchValues.integer(p.degree(), "degree"),
				SearchValues.decimal(p.allowance(), "allowance"),
				SearchValues.bool(p.active(), "active"));
	}
}
