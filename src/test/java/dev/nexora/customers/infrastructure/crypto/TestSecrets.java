package dev.nexora.customers.infrastructure.crypto;

import java.security.SecureRandom;

final class TestSecrets {

    private static final int SECRET_LENGTH_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private TestSecrets() {
    }

    static byte[] randomKey() {
        byte[] key = new byte[SECRET_LENGTH_BYTES];
        RANDOM.nextBytes(key);
        return key;
    }
}
