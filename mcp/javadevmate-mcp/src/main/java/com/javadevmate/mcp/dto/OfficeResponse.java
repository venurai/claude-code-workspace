package com.javadevmate.mcp.dto;

import com.javadevmate.mcp.entity.Office;

/** Response body. Never return the JPA entity itself. */
public record OfficeResponse(
		String officeCode,
		String city,
		String phone,
		String addressLine1,
		String addressLine2,
		String state,
		String country,
		String postalCode,
		String territory) {

	public static OfficeResponse from(Office office) {
		return new OfficeResponse(
				office.getOfficeCode(),
				office.getCity(),
				office.getPhone(),
				office.getAddressLine1(),
				office.getAddressLine2(),
				office.getState(),
				office.getCountry(),
				office.getPostalCode(),
				office.getTerritory());
	}
}
