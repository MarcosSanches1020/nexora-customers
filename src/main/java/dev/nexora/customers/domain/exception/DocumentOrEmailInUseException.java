package dev.nexora.customers.domain.exception;

public class DocumentOrEmailInUseException extends RuntimeException {

    public DocumentOrEmailInUseException() {
        super("CPF ou email ja usado por outro cliente");
    }
}
