package employee.api.manager.dto;

/** Matches the `ActivationResponse` schema in docs/api-contract/manager.yaml. */
public record ActivationResponse(Integer id, boolean active, String message) {
}
