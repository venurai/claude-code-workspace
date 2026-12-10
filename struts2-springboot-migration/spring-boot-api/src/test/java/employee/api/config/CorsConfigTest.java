package employee.api.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/**
 * Checks CORS at request level: a preflight from the allowed origin is accepted,
 * and one from any other origin is rejected. Uses a small MVC context, not the full app.
 */
class CorsConfigTest {

	private static final String ALLOWED = "http://localhost:5173";

	private final MockMvc mvc = buildMvc();

	@Test
	void preflightFromAllowedOriginIsAccepted() throws Exception {
		mvc.perform(options("/ping")
						.header("Origin", ALLOWED)
						.header("Access-Control-Request-Method", "PATCH"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", ALLOWED))
				.andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("PATCH")))
				.andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
	}

	@Test
	void preflightFromOtherOriginIsRejected() throws Exception {
		mvc.perform(options("/ping")
						.header("Origin", "http://evil.example")
						.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isForbidden())
				.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}

	@Test
	void simpleRequestFromAllowedOriginGetsCorsHeader() throws Exception {
		mvc.perform(get("/ping").header("Origin", ALLOWED))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", ALLOWED));
	}

	private static MockMvc buildMvc() {
		AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
		context.setServletContext(new MockServletContext());
		context.register(TestWebConfig.class);
		context.refresh();
		return MockMvcBuilders.webAppContextSetup(context).build();
	}

	@Configuration
	@EnableWebMvc
	@Import({ CorsConfig.class, PingController.class })
	static class TestWebConfig {
	}

	@RestController
	static class PingController {

		@GetMapping("/ping")
		String ping() {
			return "pong";
		}
	}
}
