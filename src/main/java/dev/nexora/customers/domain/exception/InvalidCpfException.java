package dev.nexora.customers.domain.exception;

public class InvalidCpfException extends RuntimeException {

    public InvalidCpfException(String reason) {
        super(reason);
    }
}
