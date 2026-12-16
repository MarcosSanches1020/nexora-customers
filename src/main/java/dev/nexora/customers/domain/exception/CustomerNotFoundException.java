package dev.nexora.customers.domain.exception;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException() {
        super("esta identidade ainda nao tem cadastro de cliente");
    }
}
