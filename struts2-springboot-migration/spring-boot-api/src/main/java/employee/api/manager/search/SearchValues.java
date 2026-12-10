package employee.api.manager.search;

import employee.api.exception.InvalidRequestException;

/**
 * Parsing rules for search filters, as written in docs/api-contract/manager.yaml.
 * Each rule matches the legacy ManagerDao.isNotEmpty behavior (inventory §4.2):
 *
 * - Blank (empty or whitespace only) means "no filter" for every filter.
 * - The string "0" means "no filter" for text, integer and boolean filters.
 * - Integer filters that parse to 0 (for example "00") are "no filter" (legacy: Integer 0 is ignored).
 * - Decimal filters (salary, allowance) treat 0 as a real value and filter on it (legacy: a Double 0.0 is not ignored).
 * - Boolean filters accept only true or false (case-insensitive). Anything else is a 400.
 */
final class SearchValues {

	private SearchValues() {
	}

	/** True when the raw value means "no filter" for text, integer and boolean filters. */
	static boolean isNoFilter(String raw) {
		return raw == null || raw.isBlank() || raw.trim().equals("0");
	}

	static String text(String raw) {
		return isNoFilter(raw) ? null : raw;
	}

	static Integer integer(String raw, String name) {
		if (isNoFilter(raw)) {
			return null;
		}
		Integer value = parseInteger(raw, name);
		return value == 0 ? null : value;
	}

	static Short shortValue(String raw, String name) {
		if (isNoFilter(raw)) {
			return null;
		}
		Short value;
		try {
			value = Short.valueOf(raw.trim());
		} catch (NumberFormatException e) {
			throw invalid(name);
		}
		return value == 0 ? null : value;
	}

	/** Decimal filter. Blank means no filter; any number, including 0, is a filter. */
	static Double decimal(String raw, String name) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		double value;
		try {
			value = Double.parseDouble(raw.trim());
		} catch (NumberFormatException e) {
			throw invalid(name);
		}
		if (!Double.isFinite(value)) {
			throw invalid(name);
		}
		return value;
	}

	static Boolean bool(String raw, String name) {
		if (isNoFilter(raw)) {
			return null;
		}
		String value = raw.trim();
		if (value.equalsIgnoreCase("true")) {
			return Boolean.TRUE;
		}
		if (value.equalsIgnoreCase("false")) {
			return Boolean.FALSE;
		}
		throw invalid(name);
	}

	private static Integer parseInteger(String raw, String name) {
		try {
			return Integer.valueOf(raw.trim());
		} catch (NumberFormatException e) {
			throw invalid(name);
		}
	}

	private static InvalidRequestException invalid(String name) {
		return new InvalidRequestException("Invalid value for " + name);
	}
}
