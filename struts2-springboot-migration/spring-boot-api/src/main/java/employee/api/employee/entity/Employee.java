package employee.api.employee.entity;

import employee.api.address.entity.Address;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Maps the existing `employee` table (emp_* columns). Read-only in slice 1.
 * Column types are checked against the live schema under ddl-auto: validate.
 */
@Entity
@Table(name = "employee")
public class Employee {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "emp_id")
	private Integer id;

	@Column(name = "emp_cpr")
	private Integer cpr;

	@Column(name = "emp_name")
	private String name;

	@Column(name = "emp_age")
	private Short age;

	@Column(name = "emp_email")
	private String email;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(name = "emp_gender", length = 1)
	private String gender;

	@Column(name = "emp_mobile")
	private Integer mobile;

	/** DOUBLE in the schema. Kept as Double on purpose (decision D-001). */
	@Column(name = "emp_salary")
	private Double salary;

	@ManyToOne(fetch = FetchType.LAZY, optional = true)
	@JoinColumn(name = "emp_address_id")
	private Address address;

	@Column(name = "emp_active")
	private Boolean active;

	protected Employee() {
	}

	public Integer getId() {
		return id;
	}

	public Integer getCpr() {
		return cpr;
	}

	public String getName() {
		return name;
	}

	public Short getAge() {
		return age;
	}

	public String getEmail() {
		return email;
	}

	public String getGender() {
		return gender;
	}

	public Integer getMobile() {
		return mobile;
	}

	public Double getSalary() {
		return salary;
	}

	public Address getAddress() {
		return address;
	}

	public Boolean getActive() {
		return active;
	}
}
