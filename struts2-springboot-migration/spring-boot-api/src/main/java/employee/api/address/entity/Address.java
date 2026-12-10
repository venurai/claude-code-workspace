package employee.api.address.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Maps the existing `address` table (addr_* columns). Read-only in slice 1. */
@Entity
@Table(name = "address")
public class Address {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "addr_id")
	private Integer id;

	@Column(name = "addr_building")
	private Integer building;

	@Column(name = "addr_road")
	private Integer road;

	@Column(name = "addr_block")
	private Integer block;

	@Column(name = "addr_city")
	private String city;

	@Column(name = "addr_active")
	private Boolean active;

	@Column(name = "addr_creation_date", insertable = false, updatable = false)
	private LocalDateTime creationDate;

	@Column(name = "addr_creation_user")
	private String creationUser;

	@Column(name = "addr_update_date", insertable = false, updatable = false)
	private LocalDateTime updateDate;

	@Column(name = "addr_update_user")
	private String updateUser;

	protected Address() {
	}

	public Integer getId() {
		return id;
	}

	public Integer getBuilding() {
		return building;
	}

	public Integer getRoad() {
		return road;
	}

	public Integer getBlock() {
		return block;
	}

	public String getCity() {
		return city;
	}

	public Boolean getActive() {
		return active;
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
