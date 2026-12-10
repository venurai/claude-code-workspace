package employee.api.manager.entity;

import employee.api.employee.entity.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Maps the existing `manager` table. Its primary key is the employee id (mngr_id = emp_id),
 * so the id is derived from the employee (@MapsId, see CLAUDE.md §5). Read-only in slice 1.
 * The active flag is not stored here: a manager's active flag is employee.emp_active.
 */
@Entity
@Table(name = "manager")
public class Manager {

	@Id
	@Column(name = "mngr_id")
	private Integer id;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "mngr_id")
	private Employee employee;

	@Column(name = "mngr_degree")
	private Integer degree;

	/** DOUBLE in the schema. Kept as Double on purpose (decision D-001). */
	@Column(name = "mngr_allowance")
	private Double allowance;

	@Column(name = "mngr_creation_date", insertable = false, updatable = false)
	private LocalDateTime creationDate;

	@Column(name = "mngr_creation_user")
	private String creationUser;

	@Column(name = "mngr_update_date", insertable = false, updatable = false)
	private LocalDateTime updateDate;

	@Column(name = "mngr_update_user")
	private String updateUser;

	protected Manager() {
	}

	public Integer getId() {
		return id;
	}

	public Employee getEmployee() {
		return employee;
	}

	public Integer getDegree() {
		return degree;
	}

	public Double getAllowance() {
		return allowance;
	}

	public LocalDateTime getCreationDate() {
		return creationDate;
	}

	public String getCreationUser() {
		return creationUser;
	}

	public LocalDateTime getUpdateDate() {
		return updateDate;
	}

	public String getUpdateUser() {
		return updateUser;
	}
}
