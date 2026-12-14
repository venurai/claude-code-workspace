package com.javadevmate.mcp.tools.server;

import com.javadevmate.mcp.common.PageParams;
import com.javadevmate.mcp.common.PageResponse;
import com.javadevmate.mcp.dto.OfficeResponse;
import com.javadevmate.mcp.service.OfficeService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** Read-only MCP tools over the offices table. They call OfficeService and never write. */
@Component
public class OfficeTools {

	private final OfficeService officeService;

	public OfficeTools(OfficeService officeService) {
		this.officeService = officeService;
	}

	@McpTool(name = "list_offices",
			description = "List classicmodels offices, one page at a time. pageNo defaults to 1, rowCount defaults to 10 (max 20).")
	public PageResponse<OfficeResponse> listOffices(
			@McpToolParam(description = "Page number, starting at 1", required = false) Integer pageNo,
			@McpToolParam(description = "Rows per page, 1 to 20", required = false) Integer rowCount) {
		return officeService.list(PageParams.of(pageNo, rowCount));
	}

	@McpTool(name = "get_office", description = "Get one classicmodels office by its officeCode (for example \"1\").")
	public OfficeResponse getOffice(
			@McpToolParam(description = "The officeCode of the office (max 10 characters)", required = true) String officeCode) {
		return officeService.get(officeCode);
	}
}
