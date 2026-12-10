package employee.api.exception;

/**
 * Error body. Matches the Error schema in docs/api-contract/manager.yaml.
 */
public record ErrorResponse(String message) {
}
