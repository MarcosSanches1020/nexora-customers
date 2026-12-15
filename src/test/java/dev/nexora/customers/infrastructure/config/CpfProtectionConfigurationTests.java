package dev.nexora.customers.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.port.CpfBlindIndex;
import dev.nexora.customers.domain.port.CpfCipher;
import dev.nexora.customers.infrastructure.crypto.AesGcmCpfCipher;
import dev.nexora.customers.infrastructure.crypto.HmacSha256CpfBlindIndex;

class CpfProtectionConfigurationTests {

    private static final String ENCRYPTION_KEY = "CUSTOMERS_CPF_ENCRYPTION_KEY";
    private static final String HASH_PEPPER = "CUSTOMERS_CPF_HASH_PEPPER";
    private static final byte[] KEY_BYTES = filledWith(1);
    private static final byte[] PEPPER_BYTES = filledWith(2);
    private static final String KEY_SECRET = Base64.getEncoder().encodeToString(KEY_BYTES);
    private static final String PEPPER_SECRET = Base64.getEncoder().encodeToString(PEPPER_BYTES);
    private static final String SIXTEEN_BYTE_SECRET = Base64.getEncoder().encodeToString(new byte[16]);
    private static final Cpf CPF = new Cpf("52998224725");

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(CpfProtectionConfiguration.class);

    @Test
    void cipherUsesTheKeyFromTheEnvironment() {
        AesGcmCpfCipher referenceCipher = new AesGcmCpfCipher(KEY_BYTES);

        environmentWithBothSecrets().run(context -> {
            byte[] encrypted = context.getBean(CpfCipher.class).encrypt(CPF);

            assertThat(referenceCipher.decrypt(encrypted)).isEqualTo(CPF);
        });
    }

    @Test
    void blindIndexUsesThePepperFromTheEnvironment() {
        HmacSha256CpfBlindIndex referenceIndex = new HmacSha256CpfBlindIndex(PEPPER_BYTES);

        environmentWithBothSecrets().run(context ->
                assertThat(context.getBean(CpfBlindIndex.class).hash(CPF)).isEqualTo(referenceIndex.hash(CPF)));
    }

    @Test
    void refusesToStartWithEncryptionKeyOfWrongLength() {
        contextRunner
                .withPropertyValues(ENCRYPTION_KEY + "=" + SIXTEEN_BYTE_SECRET, HASH_PEPPER + "=" + PEPPER_SECRET)
                .run(context -> assertThat(context)
                        .hasFailed()
                        .getFailure()
                        .rootCause()
                        .isInstanceOf(InvalidSecretException.class)
                        .hasMessageContaining(ENCRYPTION_KEY));
    }

    @Test
    void refusesToStartWithPepperThatIsNotBase64() {
        contextRunner
                .withPropertyValues(ENCRYPTION_KEY + "=" + KEY_SECRET, HASH_PEPPER + "=nao-e-base64!")
                .run(context -> assertThat(context)
                        .hasFailed()
                        .getFailure()
                        .rootCause()
                        .isInstanceOf(InvalidSecretException.class)
                        .hasMessageContaining(HASH_PEPPER));
    }

    private ApplicationContextRunner environmentWithBothSecrets() {
        return contextRunner.withPropertyValues(ENCRYPTION_KEY + "=" + KEY_SECRET, HASH_PEPPER + "=" + PEPPER_SECRET);
    }

    private static byte[] filledWith(int value) {
        byte[] secret = new byte[32];
        Arrays.fill(secret, (byte) value);
        return secret;
    }
}
