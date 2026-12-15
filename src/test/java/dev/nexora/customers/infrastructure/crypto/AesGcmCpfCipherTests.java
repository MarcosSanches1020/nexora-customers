package dev.nexora.customers.infrastructure.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import dev.nexora.customers.domain.model.Cpf;

class AesGcmCpfCipherTests {

    private static final Cpf CPF = new Cpf("52998224725");

    private final AesGcmCpfCipher cipher = new AesGcmCpfCipher(TestSecrets.randomKey());

    @Test
    void decryptingTheCiphertextGivesBackTheOriginalCpf() {
        byte[] encrypted = cipher.encrypt(CPF);

        assertThat(cipher.decrypt(encrypted)).isEqualTo(CPF);
    }

    @Test
    void encryptingTheSameCpfTwiceProducesDifferentBytesThatBothDecrypt() {
        byte[] first = cipher.encrypt(CPF);
        byte[] second = cipher.encrypt(CPF);

        assertThat(first).isNotEqualTo(second);
        assertThat(cipher.decrypt(first)).isEqualTo(CPF);
        assertThat(cipher.decrypt(second)).isEqualTo(CPF);
    }

    @Test
    void outputIsIvPlusCiphertextPlusFullLengthTag() {
        int ivBytes = 12;
        int tagBytes = 16;

        assertThat(cipher.encrypt(CPF)).hasSize(ivBytes + CPF.digits().length() + tagBytes);
    }

    @Test
    void ciphertextDoesNotContainTheDigitsInClear() {
        byte[] encrypted = cipher.encrypt(CPF);

        assertThat(new String(encrypted, StandardCharsets.ISO_8859_1))
                .doesNotContain(CPF.digits());
    }

    @Test
    void rejectsTamperedCiphertext() {
        byte[] tampered = cipher.encrypt(CPF);
        tampered[tampered.length / 2] ^= 1;

        assertThatThrownBy(() -> cipher.decrypt(tampered))
                .isInstanceOf(CpfDecryptionException.class);
    }

    @Test
    void rejectsCiphertextProducedWithAnotherKey() {
        byte[] fromAnotherKey = new AesGcmCpfCipher(TestSecrets.randomKey()).encrypt(CPF);

        assertThatThrownBy(() -> cipher.decrypt(fromAnotherKey))
                .isInstanceOf(CpfDecryptionException.class);
    }

    @Test
    void rejectsCiphertextTooShortToCarryTheIv() {
        byte[] truncated = Arrays.copyOf(cipher.encrypt(CPF), 5);

        assertThatThrownBy(() -> cipher.decrypt(truncated))
                .isInstanceOf(CpfDecryptionException.class);
    }
}
