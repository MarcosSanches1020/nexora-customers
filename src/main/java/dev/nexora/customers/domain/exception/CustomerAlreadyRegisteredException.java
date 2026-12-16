package dev.nexora.customers.domain.exception;

public class CustomerAlreadyRegisteredException extends RuntimeException {

    public CustomerAlreadyRegisteredException() {
        super("esta identidade ja tem cadastro de cliente");
    }
}
