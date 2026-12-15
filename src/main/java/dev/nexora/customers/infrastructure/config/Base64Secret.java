package dev.nexora.customers.infrastructure.config;

import java.util.Base64;

/** A mensagem de erro nunca carrega o valor: e segredo, e o erro vai para o log. */
final class Base64Secret {

    static final int REQUIRED_LENGTH_BYTES = 32;

    private Base64Secret() {
    }

    static byte[] decode256Bit(String variable, String base64) {
        byte[] secret = decode(variable, base64);
        if (secret.length != REQUIRED_LENGTH_BYTES) {
            throw new InvalidSecretException(variable,
                    "precisa ter " + REQUIRED_LENGTH_BYTES + " bytes, tem " + secret.length + " bytes");
        }
        return secret;
    }

    private static byte[] decode(String variable, String base64) {
        try {
            return Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            throw new InvalidSecretException(variable, "nao e Base64 valido");
        }
    }
}
