package employee.api.manager.search;

import employee.api.manager.ManagerDbTestSupport;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.transaction.annotation.Transactional;

/** One test per search rule in docs/api-contract/manager.yaml (GET /managers). */
@Transactional
class ManagerSearchRulesTest extends ManagerDbTestSupport {

	/** Creates a manager with an address, salary and allowance. Returns the manager id. */
	private int manager(String name, int addressId, boolean empActive, Integer degree, Double allowance,
			double salary) {
		int id = insertEmployee(name, "probe@example.test", addressId, empActive, salary);
		insertManager(id, degree, allowance);
		return id;
	}

	private int addressId() {
		return insertAddress("Dhaka", true);
	}

	@Test
	void noParametersReturnsEveryJoinedManagerWithDefaultPaging() throws Exception {
		search().andExpect(status().isOk())
				.andExpect(jsonPath("$.totalRows").value(joinedCount()))
				.andExpect(jsonPath("$.pageNo").value(1))
				.andExpect(jsonPath("$.rowCount").value(10));
	}

	@Test
	void resultsAreOrderedById() throws Exception {
		int first = manager("Order Probe", addressId(), true, 1, 10.0, 100.0);
		int second = manager("Order Probe", addressId(), true, 2, 20.0, 200.0);

		search("name", "Order Probe")
				.andExpect(jsonPath("$.managers[0].id").value(first))
				.andExpect(jsonPath("$.managers[1].id").value(second));
	}

	@Test
	void blankTextIsNoFilter() throws Exception {
		manager("Blank Probe", addressId(), true, 1, 10.0, 100.0);

		search("name", "", "email", "   ")
				.andExpect(jsonPath("$.totalRows").value(joinedCount()));
	}

	@Test
	void zeroTextIsNoFilter() throws Exception {
		manager("Zero Probe", addressId(), true, 1, 10.0, 100.0);

		search("name", "0", "email", "0")
				.andExpect(jsonPath("$.totalRows").value(joinedCount()));
	}

	@Test
	void zeroIntegerIsNoFilterForIdCprAndDegree() throws Exception {
		int addr = addressId();
		manager("Zero Int Probe", addr, true, 1, 10.0, 100.0);
		manager("Zero Int Probe", addr, true, 2, 20.0, 200.0);

		search("name", "Zero Int Probe", "id", "0")
				.andExpect(jsonPath("$.totalRows").value(2));
		search("name", "Zero Int Probe", "cpr", "0")
				.andExpect(jsonPath("$.totalRows").value(2));
		search("name", "Zero Int Probe", "degree", "0")
				.andExpect(jsonPath("$.totalRows").value(2));
	}

	@Test
	void integerStringThatParsesToZeroIsNoFilter() throws Exception {
		int addr = addressId();
		manager("Double Zero Probe", addr, true, 1, 10.0, 100.0);
		manager("Double Zero Probe", addr, true, 2, 20.0, 200.0);

		// Legacy: an Integer 0 is ignored, so "00" (which parses to 0) is also no filter.
		search("name", "Double Zero Probe", "degree", "00")
				.andExpect(jsonPath("$.totalRows").value(2));
	}

	@Test
	void salaryZeroIsAFilterAndMatchesOnlyZeroSalary() throws Exception {
		int addr = addressId();
		int zero = manager("Salary Probe", addr, true, 1, 10.0, 0.0);
		manager("Salary Probe", addr, true, 2, 20.0, 500.0);

		search("name", "Salary Probe", "salary", "0")
				.andExpect(jsonPath("$.totalRows").value(1))
				.andExpect(jsonPath("$.managers[0].id").value(zero));
	}

	@Test
	void emptySalaryIsNoFilter() throws Exception {
		int addr = addressId();
		manager("Salary Probe", addr, true, 1, 10.0, 0.0);
		manager("Salary Probe", addr, true, 2, 20.0, 500.0);

		search("name", "Salary Probe", "salary", "")
				.andExpect(jsonPath("$.totalRows").value(2));
	}

	@Test
	void allowanceZeroIsAFilterAndMatchesOnlyZeroAllowance() throws Exception {
		int addr = addressId();
		int zero = manager("Allowance Probe", addr, true, 1, 0.0, 100.0);
		manager("Allowance Probe", addr, true, 2, 150.0, 100.0);

		search("name", "Allowance Probe", "allowance", "0")
				.andExpect(jsonPath("$.totalRows").value(1))
				.andExpect(jsonPath("$.managers[0].id").value(zero));
	}

	@Test
	void emptyAllowanceIsNoFilter() throws Exception {
		int addr = addressId();
		manager("Allowance Probe", addr, true, 1, 0.0, 100.0);
		manager("Allowance Probe", addr, true, 2, 150.0, 100.0);

		search("name", "Allowance Probe", "allowance", "")
				.andExpect(jsonPath("$.totalRows").value(2));
	}

	@Test
	void activeZeroAndEmptyAreNoFilter() throws Exception {
		int addr = addressId();
		manager("Active Probe", addr, true, 1, 10.0, 100.0);
		manager("Active Probe", addr, false, 2, 20.0, 200.0);

		search("name", "Active Probe", "active", "0")
				.andExpect(jsonPath("$.totalRows").value(2));
		search("name", "Active Probe", "active", "")
				.andExpect(jsonPath("$.totalRows").value(2));
	}

	@Test
	void activeFalseAndTrueFilterCaseInsensitively() throws Exception {
		int addr = addressId();
		int active = manager("Active Probe", addr, true, 1, 10.0, 100.0);
		int inactive = manager("Active Probe", addr, false, 2, 20.0, 200.0);

		search("name", "Active Probe", "active", "false")
				.andExpect(jsonPath("$.totalRows").value(1))
				.andExpect(jsonPath("$.managers[0].id").value(inactive));
		search("name", "Active Probe", "active", "TRUE")
				.andExpect(jsonPath("$.totalRows").value(1))
				.andExpect(jsonPath("$.managers[0].id").value(active));
	}

	@Test
	void addressActiveFilterUsesTheAddressFlag() throws Exception {
		int activeAddr = insertAddress("Active City", true);
		int inactiveAddr = insertAddress("Inactive City", false);
		manager("Address Active Probe", activeAddr, true, 1, 10.0, 100.0);
		int onInactive = manager("Address Active Probe", inactiveAddr, true, 2, 20.0, 200.0);

		search("name", "Address Active Probe", "addressActive", "false")
				.andExpect(jsonPath("$.totalRows").value(1))
				.andExpect(jsonPath("$.managers[0].id").value(onInactive));
		search("name", "Address Active Probe", "addressActive", "0")
				.andExpect(jsonPath("$.totalRows").value(2));
	}

	@Test
	void managerWithoutAddressIsExcludedByTheInnerJoin() throws Exception {
		int addr = addressId();
		int withAddress = manager("Join Probe", addr, true, 1, 10.0, 100.0);
		int withoutAddress = insertEmployee("Join Probe", "probe@example.test", null, true, 100.0);
		insertManager(withoutAddress, 2, 20.0);

		search("name", "Join Probe")
				.andExpect(jsonPath("$.totalRows").value(1))
				.andExpect(jsonPath("$.managers[0].id").value(withAddress));
	}

	@Test
	void pagingReturnsTheRequestedPageAndCountsAllRows() throws Exception {
		int addr = addressId();
		int[] ids = new int[7];
		for (int i = 0; i < ids.length; i++) {
			ids[i] = manager("Paging Probe", addr, true, i + 1, 10.0, 100.0);
		}

		search("name", "Paging Probe", "pageNo", "2", "rowCount", "5")
				.andExpect(jsonPath("$.pageNo").value(2))
				.andExpect(jsonPath("$.rowCount").value(5))
				.andExpect(jsonPath("$.pageCount").value(2))
				.andExpect(jsonPath("$.totalRows").value(7))
				.andExpect(jsonPath("$.managers.length()").value(2))
				.andExpect(jsonPath("$.managers[0].id").value(ids[5]))
				.andExpect(jsonPath("$.managers[1].id").value(ids[6]));
	}

	@Test
	void pageBeyondTheLastPageIsEmptyButKeepsTotals() throws Exception {
		int addr = addressId();
		manager("Beyond Probe", addr, true, 1, 10.0, 100.0);
		manager("Beyond Probe", addr, true, 2, 20.0, 200.0);

		search("name", "Beyond Probe", "pageNo", "3", "rowCount", "5")
				.andExpect(jsonPath("$.managers").isEmpty())
				.andExpect(jsonPath("$.totalRows").value(2))
				.andExpect(jsonPath("$.pageCount").value(1));
	}

	@Test
	void noMatchesGivesZeroPagesAndEmptyList() throws Exception {
		search("name", "No Such Person Zzz")
				.andExpect(jsonPath("$.managers").isEmpty())
				.andExpect(jsonPath("$.totalRows").value(0))
				.andExpect(jsonPath("$.pageCount").value(0));
	}

	@ParameterizedTest
	@CsvSource({
			"id,abc",
			"cpr,1.5",
			"age,old",
			"mobile,abc",
			"degree,1.5",
			"addressId,x",
			"salary,abc",
			"salary,NaN",
			"salary,Infinity",
			"allowance,abc",
			"active,maybe",
			"addressActive,yes",
			"pageNo,0",
			"rowCount,0",
			"rowCount,21"
	})
	void invalidValueGives400WithInvalidRequestMessage(String name, String value) throws Exception {
		search(name, value)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid request"));
	}
}
