package dev.nexora.customers.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.port.CpfBlindIndex;
import dev.nexora.customers.domain.port.CpfCipher;

class CpfProtectionConfigurationTests {

    private static final String ENCRYPTION_KEY = "CUSTOMERS_CPF_ENCRYPTION_KEY";
    private static final String HASH_PEPPER = "CUSTOMERS_CPF_HASH_PEPPER";
    private static final String VALID_SECRET = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String SIXTEEN_BYTE_SECRET = Base64.getEncoder().encodeToString(new byte[16]);

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(CpfProtectionConfiguration.class);

    @Test
    void wiresCipherAndBlindIndexFromTheEnvironment() {
        contextRunner
                .withPropertyValues(ENCRYPTION_KEY + "=" + VALID_SECRET, HASH_PEPPER + "=" + VALID_SECRET)
                .run(context -> {
                    Cpf cpf = new Cpf("52998224725");
                    CpfCipher cipher = context.getBean(CpfCipher.class);

                    assertThat(cipher.decrypt(cipher.encrypt(cpf))).isEqualTo(cpf);
                    assertThat(context.getBean(CpfBlindIndex.class).hash(cpf)).hasSize(32);
                });
    }

    @Test
    void refusesToStartWithEncryptionKeyOfWrongLength() {
        contextRunner
                .withPropertyValues(ENCRYPTION_KEY + "=" + SIXTEEN_BYTE_SECRET, HASH_PEPPER + "=" + VALID_SECRET)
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
                .withPropertyValues(ENCRYPTION_KEY + "=" + VALID_SECRET, HASH_PEPPER + "=nao-e-base64!")
                .run(context -> assertThat(context)
                        .hasFailed()
                        .getFailure()
                        .rootCause()
                        .isInstanceOf(InvalidSecretException.class)
                        .hasMessageContaining(HASH_PEPPER));
    }
}
