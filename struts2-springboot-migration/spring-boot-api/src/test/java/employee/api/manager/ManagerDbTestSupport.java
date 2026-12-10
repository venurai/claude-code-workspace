package employee.api.manager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared setup for database-backed search tests.
 *
 * Runs against the separate *_test schema (application-test.yml). Each test writes only its own
 * rows and is rolled back by @Transactional, so no test data is committed.
 * The guard below stops the suite if it is ever pointed at a non-test schema.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class ManagerDbTestSupport {

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	protected JdbcTemplate jdbc;

	@BeforeEach
	void requireTestDatabase() {
		String schema = jdbc.queryForObject("SELECT DATABASE()", String.class);
		assertThat(schema).as("tests must only write to a *_test schema").endsWith("_test");
	}

	/** Calls GET /managers with name/value pairs, e.g. search("name", "Hasan", "salary", "0"). */
	protected ResultActions search(String... nameValuePairs) throws Exception {
		MockHttpServletRequestBuilder request = get("/managers");
		for (int i = 0; i < nameValuePairs.length; i += 2) {
			request.param(nameValuePairs[i], nameValuePairs[i + 1]);
		}
		return mockMvc.perform(request);
	}

	/** Number of manager rows that the legacy inner joins allow (manager, employee, address). */
	protected long joinedCount() {
		return jdbc.queryForObject(
				"SELECT COUNT(*) FROM manager m "
						+ "JOIN employee e ON e.emp_id = m.mngr_id "
						+ "JOIN address a ON a.addr_id = e.emp_address_id",
				Long.class);
	}

	protected int insertAddress(String city, boolean active) {
		jdbc.update("INSERT INTO address (addr_building, addr_road, addr_block, addr_city, addr_active) "
				+ "VALUES (1, 2, 3, ?, ?)", city, active);
		return lastInsertId();
	}

	/** Inserts an employee row. addressId may be null (the employee then has no address). */
	protected int insertEmployee(String name, String email, Integer addressId, boolean active, double salary) {
		jdbc.update("INSERT INTO employee (emp_cpr, emp_name, emp_age, emp_email, emp_gender, emp_mobile, "
				+ "emp_salary, emp_address_id, emp_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
				123456789, name, (short) 30, email, "M", 33333333, salary, addressId, active);
		return lastInsertId();
	}

	/** Inserts the manager row that shares the employee's primary key. */
	protected void insertManager(int employeeId, Integer degree, Double allowance) {
		jdbc.update("INSERT INTO manager (mngr_id, mngr_degree, mngr_allowance) VALUES (?, ?, ?)",
				employeeId, degree, allowance);
	}

	private int lastInsertId() {
		return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class).intValue();
	}
}
