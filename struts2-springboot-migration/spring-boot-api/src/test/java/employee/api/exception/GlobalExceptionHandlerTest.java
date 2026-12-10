package employee.api.exception;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

	private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FailingController())
			.setControllerAdvice(new GlobalExceptionHandler())
			.build();

	@Test
	void resourceNotFoundReturns404WithErrorShape() throws Exception {
		mvc.perform(get("/missing"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Manager 999 not found"));
	}

	@Test
	void unexpectedErrorReturns500WithLegacyMessageAndNoInternalDetail() throws Exception {
		mvc.perform(get("/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.message").value("Some error occur while processing"))
				.andExpect(content().string(not(containsString("secret internal detail"))));
	}

	@Test
	void failedBodyValidationReturns400() throws Exception {
		mvc.perform(post("/items").contentType(APPLICATION_JSON).content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid request"));
	}

	@Test
	void malformedJsonReturns400() throws Exception {
		mvc.perform(post("/items").contentType(APPLICATION_JSON).content("{bad"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid request"));
	}

	@Test
	void wrongHttpMethodKeepsStatus405WithErrorShape() throws Exception {
		mvc.perform(get("/items"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.message").value("Method Not Allowed"));
	}

	@RestController
	static class FailingController {

		@GetMapping("/missing")
		void missing() {
			throw new ResourceNotFoundException("Manager 999 not found");
		}

		@GetMapping("/boom")
		void boom() {
			throw new IllegalStateException("secret internal detail");
		}

		@PostMapping("/items")
		void create(@Valid @RequestBody Item item) {
		}

		record Item(@NotBlank String name) {
		}
	}
}
