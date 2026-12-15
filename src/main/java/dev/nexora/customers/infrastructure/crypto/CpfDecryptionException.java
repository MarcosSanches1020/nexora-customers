package dev.nexora.customers.infrastructure.crypto;

public class CpfDecryptionException extends RuntimeException {

    private static final String MESSAGE = "nao foi possivel decifrar o CPF: ";

    public CpfDecryptionException(String reason) {
        super(MESSAGE + reason);
    }

    public CpfDecryptionException(Throwable cause) {
        super(MESSAGE + cause.getClass().getSimpleName(), cause);
    }
}
