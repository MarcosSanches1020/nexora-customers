package dev.nexora.customers.domain.exception;

public class InvalidCustomerDataException extends RuntimeException {

    public InvalidCustomerDataException(String reason) {
        super(reason);
    }
}
