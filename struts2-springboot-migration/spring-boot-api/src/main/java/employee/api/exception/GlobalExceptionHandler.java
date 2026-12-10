package employee.api.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Maps every error to the Error shape in docs/api-contract/manager.yaml ({ "message": ... }).
 *
 * Spring MVC's own exceptions (bad JSON, bad parameters, unknown path, wrong method) are
 * handled by the superclass, which keeps their correct status codes. Only the message is
 * replaced. Unexpected exceptions return 500 with the legacy text and are logged, which
 * the legacy app did not do.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** Legacy text from ExceptionInterceptor, kept as-is. */
	static final String UNEXPECTED_MESSAGE = "Some error occur while processing";
	static final String INVALID_REQUEST_MESSAGE = "Invalid request";

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRequest(InvalidRequestException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(INVALID_REQUEST_MESSAGE));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
		log.error("Unhandled exception", ex);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(new ErrorResponse(UNEXPECTED_MESSAGE));
	}

	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		return ResponseEntity.status(statusCode)
				.headers(headers)
				.body(new ErrorResponse(messageFor(statusCode)));
	}

	private static String messageFor(HttpStatusCode statusCode) {
		if (statusCode.value() == HttpStatus.BAD_REQUEST.value()) {
			return INVALID_REQUEST_MESSAGE;
		}
		if (statusCode.is5xxServerError()) {
			return UNEXPECTED_MESSAGE;
		}
		HttpStatus status = HttpStatus.resolve(statusCode.value());
		return status != null ? status.getReasonPhrase() : UNEXPECTED_MESSAGE;
	}
}
