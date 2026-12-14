package com.javadevmate.mcp.controller;

import com.javadevmate.mcp.common.PageParams;
import com.javadevmate.mcp.common.PageResponse;
import com.javadevmate.mcp.dto.OfficeRequest;
import com.javadevmate.mcp.dto.OfficeResponse;
import com.javadevmate.mcp.service.OfficeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** HTTP mapping only. All logic lives in OfficeService. */
@RestController
@RequestMapping("/api/offices")
public class OfficeController {

	private final OfficeService service;

	public OfficeController(OfficeService service) {
		this.service = service;
	}

	@GetMapping
	public PageResponse<OfficeResponse> list(
			@RequestParam(required = false) Integer pageNo,
			@RequestParam(required = false) Integer rowCount) {
		return service.list(PageParams.of(pageNo, rowCount));
	}

	@GetMapping("/{officeCode}")
	public OfficeResponse get(@PathVariable String officeCode) {
		return service.get(officeCode);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public OfficeResponse create(@Valid @RequestBody OfficeRequest request) {
		return service.create(request);
	}

	@PutMapping("/{officeCode}")
	public OfficeResponse update(@PathVariable String officeCode, @Valid @RequestBody OfficeRequest request) {
		return service.update(officeCode, request);
	}

	@DeleteMapping("/{officeCode}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable String officeCode) {
		service.delete(officeCode);
	}
}
