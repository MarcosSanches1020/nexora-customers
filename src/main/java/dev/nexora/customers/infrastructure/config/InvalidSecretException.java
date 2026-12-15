package dev.nexora.customers.infrastructure.config;

public class InvalidSecretException extends IllegalStateException {

    private final String variable;
    private final String reason;

    public InvalidSecretException(String variable, String reason) {
        super(variable + " " + reason);
        this.variable = variable;
        this.reason = reason;
    }

    public String getVariable() {
        return variable;
    }

    public String getReason() {
        return reason;
    }
}
