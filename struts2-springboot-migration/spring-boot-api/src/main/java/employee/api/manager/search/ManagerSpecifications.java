package employee.api.manager.search;

import employee.api.address.entity.Address;
import employee.api.employee.entity.Employee;
import employee.api.manager.entity.Manager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Builds the search query. Every filter is an equality (=) predicate, so text comparison
 * follows the column collation (utf8mb4_unicode_ci in the live schema).
 * Both joins are inner joins: a manager without an address row is excluded (legacy behavior).
 */
public final class ManagerSpecifications {

	private ManagerSpecifications() {
	}

	public static Specification<Manager> matching(ManagerFilter f) {
		return (root, query, cb) -> {
			Join<Manager, Employee> employee = root.join("employee", JoinType.INNER);
			Join<Employee, Address> address = employee.join("address", JoinType.INNER);

			List<Predicate> predicates = new ArrayList<>();
			if (f.id() != null) {
				predicates.add(cb.equal(employee.get("id"), f.id()));
			}
			if (f.cpr() != null) {
				predicates.add(cb.equal(employee.get("cpr"), f.cpr()));
			}
			if (f.name() != null) {
				predicates.add(cb.equal(employee.get("name"), f.name()));
			}
			if (f.age() != null) {
				predicates.add(cb.equal(employee.get("age"), f.age()));
			}
			if (f.email() != null) {
				predicates.add(cb.equal(employee.get("email"), f.email()));
			}
			if (f.gender() != null) {
				predicates.add(cb.equal(employee.get("gender"), f.gender()));
			}
			if (f.mobile() != null) {
				predicates.add(cb.equal(employee.get("mobile"), f.mobile()));
			}
			if (f.salary() != null) {
				predicates.add(cb.equal(employee.get("salary"), f.salary()));
			}
			if (f.addressId() != null) {
				predicates.add(cb.equal(address.get("id"), f.addressId()));
			}
			if (f.addressBuilding() != null) {
				predicates.add(cb.equal(address.get("building"), f.addressBuilding()));
			}
			if (f.addressRoad() != null) {
				predicates.add(cb.equal(address.get("road"), f.addressRoad()));
			}
			if (f.addressBlock() != null) {
				predicates.add(cb.equal(address.get("block"), f.addressBlock()));
			}
			if (f.addressCity() != null) {
				predicates.add(cb.equal(address.get("city"), f.addressCity()));
			}
			if (f.addressActive() != null) {
				predicates.add(cb.equal(address.get("active"), f.addressActive()));
			}
			if (f.degree() != null) {
				predicates.add(cb.equal(root.get("degree"), f.degree()));
			}
			if (f.allowance() != null) {
				predicates.add(cb.equal(root.get("allowance"), f.allowance()));
			}
			if (f.active() != null) {
				predicates.add(cb.equal(employee.get("active"), f.active()));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
	}
}
