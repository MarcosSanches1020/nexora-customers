package dev.nexora.customers.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

class CorsPropertiesTests {

    @Test
    void rejectsMissingOriginList() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CorsProperties(null))
                .withMessageContaining("nexora.cors.allowed-origins");
    }

    @Test
    void rejectsEmptyOriginList() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CorsProperties(List.of()))
                .withMessageContaining("nexora.cors.allowed-origins");
    }
}
