package employee.api.exception;

/**
 * A request value that cannot be used (for example "abc" in a number filter).
 * Mapped to HTTP 400 with the generic "Invalid request" message. The detail stays in the server log only.
 */
public class InvalidRequestException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public InvalidRequestException(String message) {
		super(message);
	}
}
