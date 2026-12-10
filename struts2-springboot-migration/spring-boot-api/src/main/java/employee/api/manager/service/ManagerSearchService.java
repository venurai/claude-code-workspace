package employee.api.manager.service;

import employee.api.manager.dto.ManagerDto;
import employee.api.manager.dto.ManagerSearchResponse;
import employee.api.manager.entity.Manager;
import employee.api.manager.repository.ManagerRepository;
import employee.api.manager.search.ManagerFilter;
import employee.api.manager.search.ManagerSearchParams;
import employee.api.manager.search.ManagerSpecifications;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Runs the manager search (F1). Paging: offset = (pageNo-1) * rowCount; results ordered by id. */
@Service
public class ManagerSearchService {

	static final int DEFAULT_PAGE_NO = 1;
	static final int DEFAULT_ROW_COUNT = 10;

	private final ManagerRepository repository;

	public ManagerSearchService(ManagerRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public ManagerSearchResponse search(ManagerSearchParams params) {
		ManagerFilter filter = ManagerFilter.from(params);
		int pageNo = params.pageNo() != null ? params.pageNo() : DEFAULT_PAGE_NO;
		int rowCount = params.rowCount() != null ? params.rowCount() : DEFAULT_ROW_COUNT;

		Page<Manager> page = repository.findAll(
				ManagerSpecifications.matching(filter),
				PageRequest.of(pageNo - 1, rowCount, Sort.by("id")));

		List<ManagerDto> rows = page.getContent().stream().map(ManagerDto::from).toList();
		return new ManagerSearchResponse(rows, pageNo, page.getTotalPages(), rowCount, page.getTotalElements());
	}
}
