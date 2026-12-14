package com.javadevmate.mcp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Maps table offices exactly. officeCode is assigned by the caller, not generated. */
@Entity
@Table(name = "offices")
public class Office {

	@Id
	@Column(name = "officeCode", length = 10, nullable = false)
	private String officeCode;

	@Column(name = "city", length = 50, nullable = false)
	private String city;

	@Column(name = "phone", length = 50, nullable = false)
	private String phone;

	@Column(name = "addressLine1", length = 50, nullable = false)
	private String addressLine1;

	@Column(name = "addressLine2", length = 50)
	private String addressLine2;

	@Column(name = "state", length = 50)
	private String state;

	@Column(name = "country", length = 50, nullable = false)
	private String country;

	@Column(name = "postalCode", length = 15, nullable = false)
	private String postalCode;

	@Column(name = "territory", length = 10, nullable = false)
	private String territory;

	protected Office() {
	}

	public Office(String officeCode) {
		this.officeCode = officeCode;
	}

	public String getOfficeCode() {
		return officeCode;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getAddressLine1() {
		return addressLine1;
	}

	public void setAddressLine1(String addressLine1) {
		this.addressLine1 = addressLine1;
	}

	public String getAddressLine2() {
		return addressLine2;
	}

	public void setAddressLine2(String addressLine2) {
		this.addressLine2 = addressLine2;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getCountry() {
		return country;
	}

	public void setCountry(String country) {
		this.country = country;
	}

	public String getPostalCode() {
		return postalCode;
	}

	public void setPostalCode(String postalCode) {
		this.postalCode = postalCode;
	}

	public String getTerritory() {
		return territory;
	}

	public void setTerritory(String territory) {
		this.territory = territory;
	}
}
