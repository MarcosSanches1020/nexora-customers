package dev.nexora.customers.infrastructure.web.security;

public class UnusableTokenException extends RuntimeException {

    public UnusableTokenException(String reason) {
        super(reason);
    }
}
