package employee.api.manager.activation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import employee.api.manager.ManagerDbTestSupport;

/**
 * PATCH /managers/{id}/active (F2). Legacy: ManagerDao.updateManagerActive writes emp_active only.
 * Each test checks the rows in the test schema, including that no other column changes.
 * emp_update_date is not auto-updated: the live column was changed in MySQL to NULL DEFAULT NULL
 * with no ON UPDATE clause (approved), and the test schema matches it.
 */
@Transactional
class ManagerActivationTest extends ManagerDbTestSupport {

	/** Creates an address, an employee and a manager row. Returns the manager id. */
	private int manager(boolean active) {
		int addressId = insertAddress("Dhaka", true);
		int id = insertEmployee("Probe Person", "probe@example.test", addressId, active, 500.0);
		insertManager(id, 2, 150.0);
		return id;
	}

	private ResultActions patchActive(Object id, String body) throws Exception {
		return mockMvc.perform(patch("/managers/{id}/active", id)
				.contentType(MediaType.APPLICATION_JSON)
				.content(body));
	}

	private Map<String, Object> employeeRow(int id) {
		return jdbc.queryForMap("SELECT * FROM employee WHERE emp_id = ?", id);
	}

	private Map<String, Object> managerRow(int id) {
		return jdbc.queryForMap("SELECT * FROM manager WHERE mngr_id = ?", id);
	}

	private Map<String, Object> addressRow(int employeeId) {
		Integer addressId = (Integer) employeeRow(employeeId).get("emp_address_id");
		return jdbc.queryForMap("SELECT * FROM address WHERE addr_id = ?", addressId);
	}

	/** Asserts that the only differences in `after` are the columns listed in `allowed`. */
	private static void assertNoOtherChanges(Map<String, Object> before, Map<String, Object> after, String... allowed) {
		for (String column : before.keySet()) {
			if (java.util.List.of(allowed).contains(column)) {
				continue;
			}
			assertThat(after.get(column)).as(column).isEqualTo(before.get(column));
		}
	}

	private boolean empActive(int id) {
		return jdbc.queryForObject("SELECT emp_active FROM employee WHERE emp_id = ?", Boolean.class, id);
	}

	@Test
	void activatesDeactivatedManagerAndReturnsLegacyMessage() throws Exception {
		int id = manager(false);

		patchActive(id, "{\"active\":true}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.active").value(true))
				.andExpect(jsonPath("$.message").value("Manger " + id + " has been activated successfully"));

		assertThat(empActive(id)).isTrue();
	}

	@Test
	void deactivatesActiveManagerAndReturnsLegacyMessage() throws Exception {
		int id = manager(true);

		patchActive(id, "{\"active\":false}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false))
				.andExpect(jsonPath("$.message").value("Manger " + id + " has been deactivated successfully"));

		assertThat(empActive(id)).isFalse();
	}

	@Test
	void changesOnlyEmpActiveInTheEmployeeRow() throws Exception {
		int id = manager(true);
		Map<String, Object> employeeBefore = employeeRow(id);

		patchActive(id, "{\"active\":false}").andExpect(status().isOk());

		assertNoOtherChanges(employeeBefore, employeeRow(id), "emp_active");
		assertThat(empActive(id)).isFalse();
	}

	@Test
	void leavesTheManagerAndAddressRowsUnchanged() throws Exception {
		int id = manager(true);
		Map<String, Object> managerBefore = managerRow(id);
		Map<String, Object> addressBefore = addressRow(id);

		patchActive(id, "{\"active\":false}").andExpect(status().isOk());

		assertThat(managerRow(id)).isEqualTo(managerBefore);
		assertThat(addressRow(id)).isEqualTo(addressBefore);
	}

	@Test
	void unknownIdGives404AndChangesNothing() throws Exception {
		int id = manager(true);
		Map<String, Object> employeeBefore = employeeRow(id);

		patchActive(999999, "{\"active\":false}")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Manager 999999 not found"));

		assertNoOtherChanges(employeeBefore, employeeRow(id));
		assertThat(empActive(id)).isTrue();
	}

	@Test
	void employeeWithoutManagerRowGives404AndIsNotChanged() throws Exception {
		int addressId = insertAddress("Dhaka", true);
		int employeeId = insertEmployee("Plain Employee", "plain@example.test", addressId, true, 300.0);
		Map<String, Object> employeeBefore = employeeRow(employeeId);

		patchActive(employeeId, "{\"active\":false}")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Manager " + employeeId + " not found"));

		assertNoOtherChanges(employeeBefore, employeeRow(employeeId));
		assertThat(empActive(employeeId)).isTrue();
	}

	@Test
	void missingActiveGives400AndChangesNothing() throws Exception {
		int id = manager(true);
		Map<String, Object> employeeBefore = employeeRow(id);

		patchActive(id, "{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid request"));

		assertNoOtherChanges(employeeBefore, employeeRow(id));
		assertThat(empActive(id)).isTrue();
	}

	@org.junit.jupiter.params.ParameterizedTest
	@org.junit.jupiter.params.provider.ValueSource(strings = {
			"{\"active\":null}",
			"{\"active\":\"maybe\"}",
			"{\"active\":\"true\"}",
			"{\"active\":\"false\"}",
			"{\"active\":1}",
			"{\"active\":0}",
			"{\"active\":[]}",
			"{\"active\":",
			""
	})
	void nonBooleanOrMalformedBodyGives400AndChangesNothing(String body) throws Exception {
		int id = manager(true);
		Map<String, Object> employeeBefore = employeeRow(id);

		patchActive(id, body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid request"));

		assertNoOtherChanges(employeeBefore, employeeRow(id));
		assertThat(empActive(id)).isTrue();
	}

	@Test
	void nonNumericIdGives400() throws Exception {
		patchActive("abc", "{\"active\":false}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid request"));
	}
}
