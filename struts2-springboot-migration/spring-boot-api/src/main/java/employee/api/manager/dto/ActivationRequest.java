package employee.api.manager.dto;

/**
 * Body of PATCH /managers/{id}/active.
 * `active` is typed as Object on purpose: Jackson would coerce "true", "false", 1 and 0 into
 * booleans, but the contract accepts only a JSON boolean. The controller checks the type.
 */
public record ActivationRequest(Object active) {
}
