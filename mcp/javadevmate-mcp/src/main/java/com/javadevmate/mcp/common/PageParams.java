package com.javadevmate.mcp.common;

import org.springframework.data.domain.PageRequest;

/**
 * Paging for list endpoints. pageNo defaults to 1, rowCount to 10, and rowCount is capped at 20.
 */
public record PageParams(int pageNo, int rowCount) {

	public static final int DEFAULT_PAGE_NO = 1;
	public static final int DEFAULT_ROW_COUNT = 10;
	public static final int MAX_ROW_COUNT = 20;

	public PageParams {
		if (pageNo < 1) {
			throw new InvalidRequestException("pageNo must be at least 1");
		}
		if (rowCount < 1 || rowCount > MAX_ROW_COUNT) {
			throw new InvalidRequestException("rowCount must be between 1 and " + MAX_ROW_COUNT);
		}
	}

	public static PageParams of(Integer pageNo, Integer rowCount) {
		return new PageParams(
				pageNo == null ? DEFAULT_PAGE_NO : pageNo,
				rowCount == null ? DEFAULT_ROW_COUNT : rowCount);
	}

	/** Spring Data pages are zero-based. */
	public PageRequest toPageRequest(org.springframework.data.domain.Sort sort) {
		return PageRequest.of(pageNo - 1, rowCount, sort);
	}
}
