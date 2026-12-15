package dev.nexora.customers.infrastructure.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.port.CpfBlindIndex;

/** Mac nao e thread-safe: uma instancia por chamada. */
public class HmacSha256CpfBlindIndex implements CpfBlindIndex {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKey pepper;

    public HmacSha256CpfBlindIndex(byte[] pepper) {
        this.pepper = new SecretKeySpec(pepper, ALGORITHM);
    }

    @Override
    public byte[] hash(Cpf cpf) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(pepper);
            return mac.doFinal(cpf.digits().getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("falha ao calcular o blind index do CPF", e);
        }
    }
}
