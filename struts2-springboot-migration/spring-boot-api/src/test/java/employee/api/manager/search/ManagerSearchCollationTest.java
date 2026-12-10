package employee.api.manager.search;

import employee.api.manager.ManagerDbTestSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pins the database behavior that equality search depends on: text comparison follows the
 * column collation (utf8mb4_unicode_ci in the live schema). Legacy used the same database,
 * so these results must stay the same. If the collation changes, these tests must fail.
 */
@Transactional
class ManagerSearchCollationTest extends ManagerDbTestSupport {

	@Test
	void allTextColumnsOfTheSearchedTablesUseUnicodeCi() {
		Long textColumns = jdbc.queryForObject(
				"SELECT COUNT(*) FROM information_schema.COLUMNS "
						+ "WHERE TABLE_SCHEMA = DATABASE() "
						+ "AND TABLE_NAME IN ('employee', 'manager', 'address') "
						+ "AND COLLATION_NAME IS NOT NULL",
				Long.class);
		Long wrongCollation = jdbc.queryForObject(
				"SELECT COUNT(*) FROM information_schema.COLUMNS "
						+ "WHERE TABLE_SCHEMA = DATABASE() "
						+ "AND TABLE_NAME IN ('employee', 'manager', 'address') "
						+ "AND COLLATION_NAME IS NOT NULL "
						+ "AND COLLATION_NAME <> 'utf8mb4_unicode_ci'",
				Long.class);

		assertThat(textColumns).isPositive();
		assertThat(wrongCollation).isZero();
	}

	@Test
	void nameMatchesRegardlessOfCase() throws Exception {
		int addr = insertAddress("Dhaka", true);
		int id = insertEmployee("Hasan", "hasan@example.test", addr, true, 100.0);
		insertManager(id, 1, 10.0);

		search("name", "hasan").andExpect(jsonPath("$.totalRows").value(1));
		search("name", "HASAN").andExpect(jsonPath("$.totalRows").value(1));
	}

	@Test
	void nameMatchesRegardlessOfAccent() throws Exception {
		int addr = insertAddress("Dhaka", true);
		int plain = insertEmployee("Hasan", "a@example.test", addr, true, 100.0);
		insertManager(plain, 1, 10.0);
		int accented = insertEmployee("Hasán", "b@example.test", addr, true, 100.0);
		insertManager(accented, 1, 10.0);

		// utf8mb4_unicode_ci treats "á" and "a" as equal.
		search("name", "Hasan").andExpect(jsonPath("$.totalRows").value(2));
	}

	@Test
	void textFilterIsEqualityNotContains() throws Exception {
		int addr = insertAddress("Dhaka", true);
		int id = insertEmployee("Hasan", "hasan@example.test", addr, true, 100.0);
		insertManager(id, 1, 10.0);

		search("name", "Has").andExpect(jsonPath("$.totalRows").value(0));
		search("name", "asan").andExpect(jsonPath("$.totalRows").value(0));
	}

	@Test
	void emailMatchesRegardlessOfCase() throws Exception {
		int addr = insertAddress("Dhaka", true);
		int id = insertEmployee("Probe", "Probe@Example.test", addr, true, 100.0);
		insertManager(id, 1, 10.0);

		search("email", "probe@example.test")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalRows").value(1));
	}
}
