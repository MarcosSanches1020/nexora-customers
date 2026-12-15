package dev.nexora.customers.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class Base64SecretTests {

    private static final String VARIABLE = "ALGUMA_CHAVE";

    @Test
    void decodesThirtyTwoBytesWrittenInBase64() {
        byte[] secret = new byte[32];
        secret[0] = 7;

        byte[] decoded = Base64Secret.decode256Bit(VARIABLE, Base64.getEncoder().encodeToString(secret));

        assertThat(decoded).isEqualTo(secret);
    }

    @ParameterizedTest
    @ValueSource(strings = {"nao-e-base64!", "a", "####"})
    void rejectsValueThatIsNotBase64(String notBase64) {
        assertThatThrownBy(() -> Base64Secret.decode256Bit(VARIABLE, notBase64))
                .isInstanceOf(InvalidSecretException.class)
                .hasMessageContaining(VARIABLE)
                .hasMessageContaining("Base64");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 16, 31, 33, 64})
    void rejectsBase64ThatDoesNotDecodeToThirtyTwoBytes(int length) {
        String wrongLength = Base64.getEncoder().encodeToString(new byte[length]);

        assertThatThrownBy(() -> Base64Secret.decode256Bit(VARIABLE, wrongLength))
                .isInstanceOf(InvalidSecretException.class)
                .hasMessageContaining(VARIABLE)
                .hasMessageContaining("32 bytes")
                .hasMessageContaining(length + " bytes");
    }

    @Test
    void rejectionMessageDoesNotExposeTheValue() {
        String shortSecret = Base64.getEncoder().encodeToString("segredo-curto".getBytes());

        assertThatThrownBy(() -> Base64Secret.decode256Bit(VARIABLE, shortSecret))
                .message()
                .doesNotContain(shortSecret);
    }
}
