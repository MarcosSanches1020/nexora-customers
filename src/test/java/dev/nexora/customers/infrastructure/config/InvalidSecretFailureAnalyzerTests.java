package dev.nexora.customers.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.diagnostics.FailureAnalysis;

class InvalidSecretFailureAnalyzerTests {

    private static final String VARIABLE = "CUSTOMERS_CPF_ENCRYPTION_KEY";

    @Test
    void namesTheVariableAndExplainsHowToFixIt() {
        Throwable bootFailure = new IllegalStateException(
                new InvalidSecretException(VARIABLE, "precisa ter 32 bytes, tem 16 bytes"));

        FailureAnalysis analysis = new InvalidSecretFailureAnalyzer().analyze(bootFailure);

        assertThat(analysis.getDescription())
                .contains(VARIABLE)
                .contains("precisa ter 32 bytes, tem 16 bytes");
        assertThat(analysis.getAction())
                .contains(VARIABLE)
                .contains("32 bytes aleatorios em Base64");
    }
}
