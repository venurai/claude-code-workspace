package employee.api.manager.dto;

import employee.api.address.entity.Address;
import java.time.LocalDateTime;

/** Matches the `address` schema in docs/api-contract/manager.yaml. */
public record AddressDto(
		Integer id,
		Integer building,
		Integer road,
		Integer block,
		String city,
		Boolean active,
		LocalDateTime creationDate,
		String creationUser,
		LocalDateTime updateDate,
		String updateUser) {

	public static AddressDto from(Address a) {
		if (a == null) {
			return null;
		}
		return new AddressDto(a.getId(), a.getBuilding(), a.getRoad(), a.getBlock(), a.getCity(),
				a.getActive(), a.getCreationDate(), a.getCreationUser(), a.getUpdateDate(), a.getUpdateUser());
	}
}
