package com.javadevmate.mcp.common;

import java.util.List;

/** One page of results, as in the approved contract. */
public record PageResponse<T>(int pageNo, int rowCount, long totalCount, List<T> items) {
}
