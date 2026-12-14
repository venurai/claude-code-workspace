package com.javadevmate.mcp.service;

import com.javadevmate.mcp.common.ConflictException;
import com.javadevmate.mcp.common.PageParams;
import com.javadevmate.mcp.common.PageResponse;
import com.javadevmate.mcp.common.ResourceNotFoundException;
import com.javadevmate.mcp.dto.OfficeRequest;
import com.javadevmate.mcp.dto.OfficeResponse;
import com.javadevmate.mcp.entity.Office;
import com.javadevmate.mcp.repository.OfficeRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OfficeService {

	private final OfficeRepository repository;

	public OfficeService(OfficeRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public PageResponse<OfficeResponse> list(PageParams params) {
		Page<Office> page = repository.findAll(params.toPageRequest(Sort.by("officeCode")));
		return new PageResponse<>(
				params.pageNo(),
				params.rowCount(),
				page.getTotalElements(),
				page.getContent().stream().map(OfficeResponse::from).toList());
	}

	@Transactional(readOnly = true)
	public OfficeResponse get(String officeCode) {
		return OfficeResponse.from(find(officeCode));
	}

	public OfficeResponse create(OfficeRequest request) {
		if (repository.existsById(request.officeCode())) {
			throw new ConflictException("Office " + request.officeCode() + " already exists");
		}
		Office office = new Office(request.officeCode());
		apply(office, request);
		return OfficeResponse.from(repository.save(office));
	}

	public OfficeResponse update(String officeCode, OfficeRequest request) {
		Office office = find(officeCode);
		// The key comes from the path. The officeCode in the body is not used to change it.
		apply(office, request);
		return OfficeResponse.from(repository.save(office));
	}

	public void delete(String officeCode) {
		Office office = find(officeCode);
		try {
			repository.delete(office);
			repository.flush();
		} catch (DataIntegrityViolationException ex) {
			throw new ConflictException("Office " + officeCode + " is referenced by employees and cannot be deleted");
		}
	}

	private Office find(String officeCode) {
		return repository.findById(officeCode)
				.orElseThrow(() -> new ResourceNotFoundException("Office " + officeCode + " not found"));
	}

	private static void apply(Office office, OfficeRequest request) {
		office.setCity(request.city());
		office.setPhone(request.phone());
		office.setAddressLine1(request.addressLine1());
		office.setAddressLine2(request.addressLine2());
		office.setState(request.state());
		office.setCountry(request.country());
		office.setPostalCode(request.postalCode());
		office.setTerritory(request.territory());
	}
}
