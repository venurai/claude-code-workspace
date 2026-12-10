package employee.api.manager.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import employee.api.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

/** Parsing rules for search filters (no database). The same rules are tested end-to-end in ManagerSearchRulesTest. */
class SearchValuesTest {

	@Test
	void nullBlankAndZeroAreNoFilterForText() {
		assertThat(SearchValues.text(null)).isNull();
		assertThat(SearchValues.text("")).isNull();
		assertThat(SearchValues.text("   ")).isNull();
		assertThat(SearchValues.text("0")).isNull();
		assertThat(SearchValues.text(" 0 ")).isNull();
	}

	@Test
	void textKeepsTheValueUntrimmedAndNonZeroTextIsAFilter() {
		assertThat(SearchValues.text(" Hasan ")).isEqualTo(" Hasan ");
		assertThat(SearchValues.text("00")).isEqualTo("00");
	}

	@Test
	void integerZeroAndBlankAreNoFilter() {
		assertThat(SearchValues.integer("", "id")).isNull();
		assertThat(SearchValues.integer("0", "id")).isNull();
		assertThat(SearchValues.integer("00", "id")).isNull();
		assertThat(SearchValues.integer("12", "id")).isEqualTo(12);
	}

	@Test
	void integerRejectsNonNumbers() {
		assertThatThrownBy(() -> SearchValues.integer("abc", "id"))
				.isInstanceOf(InvalidRequestException.class);
	}

	@Test
	void shortZeroAndBlankAreNoFilter() {
		assertThat(SearchValues.shortValue("", "age")).isNull();
		assertThat(SearchValues.shortValue("0", "age")).isNull();
		assertThat(SearchValues.shortValue("30", "age")).isEqualTo((short) 30);
		assertThatThrownBy(() -> SearchValues.shortValue("x", "age"))
				.isInstanceOf(InvalidRequestException.class);
	}

	@Test
	void decimalBlankIsNoFilterButZeroIsAFilter() {
		assertThat(SearchValues.decimal(null, "salary")).isNull();
		assertThat(SearchValues.decimal("", "salary")).isNull();
		assertThat(SearchValues.decimal("   ", "salary")).isNull();
		assertThat(SearchValues.decimal("0", "salary")).isEqualTo(0.0);
		assertThat(SearchValues.decimal("0.0", "salary")).isEqualTo(0.0);
		assertThat(SearchValues.decimal("1.5", "salary")).isEqualTo(1.5);
	}

	@Test
	void decimalRejectsNonNumbersAndNonFiniteValues() {
		for (String bad : new String[] { "abc", "NaN", "Infinity", "-Infinity" }) {
			assertThatThrownBy(() -> SearchValues.decimal(bad, "salary"))
					.as(bad)
					.isInstanceOf(InvalidRequestException.class);
		}
	}

	@Test
	void booleanZeroAndBlankAreNoFilter() {
		assertThat(SearchValues.bool(null, "active")).isNull();
		assertThat(SearchValues.bool("", "active")).isNull();
		assertThat(SearchValues.bool("0", "active")).isNull();
	}

	@Test
	void booleanAcceptsTrueAndFalseCaseInsensitively() {
		assertThat(SearchValues.bool("true", "active")).isTrue();
		assertThat(SearchValues.bool("FALSE", "active")).isFalse();
		assertThat(SearchValues.bool(" True ", "active")).isTrue();
	}

	@Test
	void booleanRejectsOtherValues() {
		for (String bad : new String[] { "yes", "1", "maybe" }) {
			assertThatThrownBy(() -> SearchValues.bool(bad, "active"))
					.as(bad)
					.isInstanceOf(InvalidRequestException.class);
		}
	}
}
