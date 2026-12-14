package com.javadevmate.mcp.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.javadevmate.mcp.common.ConflictException;
import com.javadevmate.mcp.common.PageParams;
import com.javadevmate.mcp.common.PageResponse;
import com.javadevmate.mcp.common.ResourceNotFoundException;
import com.javadevmate.mcp.dto.OfficeRequest;
import com.javadevmate.mcp.dto.OfficeResponse;
import com.javadevmate.mcp.service.OfficeService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OfficeController.class)
class OfficeControllerTest {

	private static final String BASE = "/api/offices";

	private static final String VALID_BODY = """
			{
			  "officeCode": "7",
			  "city": "Paris",
			  "phone": "+33 1 23 45 67 89",
			  "addressLine1": "1 Rue de Rivoli",
			  "addressLine2": null,
			  "state": null,
			  "country": "France",
			  "postalCode": "75001",
			  "territory": "EMEA"
			}
			""";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private OfficeService service;

	private static OfficeResponse sampleResponse() {
		return new OfficeResponse("7", "Paris", "+33 1 23 45 67 89", "1 Rue de Rivoli",
				null, null, "France", "75001", "EMEA");
	}

	private static OfficeRequest sampleRequest() {
		return new OfficeRequest("7", "Paris", "+33 1 23 45 67 89", "1 Rue de Rivoli",
				null, null, "France", "75001", "EMEA");
	}

	// ---- GET /api/offices ----

	@Test
	void list_usesDefaultPagingWhenParamsOmitted() throws Exception {
		PageResponse<OfficeResponse> page = new PageResponse<>(1, 10, 1L, List.of(sampleResponse()));
		when(service.list(any(PageParams.class))).thenReturn(page);

		mvc.perform(get(BASE))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pageNo").value(1))
				.andExpect(jsonPath("$.rowCount").value(10))
				.andExpect(jsonPath("$.totalCount").value(1))
				.andExpect(jsonPath("$.items[0].officeCode").value("7"))
				.andExpect(jsonPath("$.items[0].city").value("Paris"));

		verify(service).list(eq(new PageParams(1, 10)));
	}

	@Test
	void list_passesExplicitPagingToService() throws Exception {
		when(service.list(any(PageParams.class)))
				.thenReturn(new PageResponse<>(3, 5, 12L, List.of()));

		mvc.perform(get(BASE).param("pageNo", "3").param("rowCount", "5"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pageNo").value(3))
				.andExpect(jsonPath("$.rowCount").value(5))
				.andExpect(jsonPath("$.totalCount").value(12))
				.andExpect(jsonPath("$.items").isEmpty());

		verify(service).list(eq(new PageParams(3, 5)));
	}

	@Test
	void list_rejectsRowCountAboveMaximum() throws Exception {
		mvc.perform(get(BASE).param("rowCount", "21"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("rowCount must be between 1 and " + PageParams.MAX_ROW_COUNT));

		verify(service, never()).list(any());
	}

	@Test
	void list_rejectsPageNoBelowOne() throws Exception {
		mvc.perform(get(BASE).param("pageNo", "0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("pageNo must be at least 1"));

		verify(service, never()).list(any());
	}

	@Test
	void list_rejectsNonNumericPageNo() throws Exception {
		mvc.perform(get(BASE).param("pageNo", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid request"));

		verify(service, never()).list(any());
	}

	// ---- GET /api/offices/{officeCode} ----

	@Test
	void get_returnsOfficeWhenFound() throws Exception {
		when(service.get("7")).thenReturn(sampleResponse());

		mvc.perform(get(BASE + "/7"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.officeCode").value("7"))
				.andExpect(jsonPath("$.city").value("Paris"))
				.andExpect(jsonPath("$.territory").value("EMEA"));
	}

	@Test
	void get_returnsNotFoundWhenMissing() throws Exception {
		when(service.get("99")).thenThrow(new ResourceNotFoundException("Office 99 not found"));

		mvc.perform(get(BASE + "/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Office 99 not found"));
	}

	// ---- POST /api/offices ----

	@Test
	void create_returns201WithBodyOnValidRequest() throws Exception {
		when(service.create(any(OfficeRequest.class))).thenReturn(sampleResponse());

		mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.officeCode").value("7"))
				.andExpect(jsonPath("$.city").value("Paris"));

		verify(service).create(eq(sampleRequest()));
	}

	@Test
	void create_returns400WhenRequiredFieldBlank() throws Exception {
		String body = VALID_BODY.replace("\"city\": \"Paris\"", "\"city\": \"\"");

		mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("city")));

		verify(service, never()).create(any());
	}

	@Test
	void create_returns400WhenOfficeCodeTooLong() throws Exception {
		String body = VALID_BODY.replace("\"officeCode\": \"7\"", "\"officeCode\": \"12345678901\"");

		mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("officeCode")));

		verify(service, never()).create(any());
	}

	@Test
	void create_returns400WhenBodyIsMalformed() throws Exception {
		mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{not json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid request"));

		verify(service, never()).create(any());
	}

	@Test
	void create_returns409WhenOfficeCodeExists() throws Exception {
		when(service.create(any(OfficeRequest.class)))
				.thenThrow(new ConflictException("Office 7 already exists"));

		mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Office 7 already exists"));
	}

	// ---- PUT /api/offices/{officeCode} ----

	@Test
	void update_returnsOkWithUpdatedOffice() throws Exception {
		when(service.update(eq("7"), any(OfficeRequest.class))).thenReturn(sampleResponse());

		mvc.perform(put(BASE + "/7").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.officeCode").value("7"))
				.andExpect(jsonPath("$.city").value("Paris"));

		verify(service).update(eq("7"), eq(sampleRequest()));
	}

	@Test
	void update_returns404WhenMissing() throws Exception {
		when(service.update(eq("99"), any(OfficeRequest.class)))
				.thenThrow(new ResourceNotFoundException("Office 99 not found"));

		mvc.perform(put(BASE + "/99").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Office 99 not found"));
	}

	@Test
	void update_returns400AndSkipsServiceWhenBodyInvalid() throws Exception {
		String body = VALID_BODY.replace("\"country\": \"France\"", "\"country\": null");

		mvc.perform(put(BASE + "/7").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("country")));

		verify(service, never()).update(any(), any());
	}

	// ---- DELETE /api/offices/{officeCode} ----

	@Test
	void delete_returns204WhenDeleted() throws Exception {
		mvc.perform(delete(BASE + "/7"))
				.andExpect(status().isNoContent());

		verify(service).delete("7");
	}

	@Test
	void delete_returns404WhenMissing() throws Exception {
		org.mockito.Mockito.doThrow(new ResourceNotFoundException("Office 99 not found"))
				.when(service).delete("99");

		mvc.perform(delete(BASE + "/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Office 99 not found"));
	}

	@Test
	void delete_returns409WhenOfficeHasEmployees() throws Exception {
		org.mockito.Mockito.doThrow(new ConflictException("Office 7 is referenced by employees and cannot be deleted"))
				.when(service).delete("7");

		mvc.perform(delete(BASE + "/7"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value(containsString("referenced by employees")));
	}
}
