package dev.nexora.customers.infrastructure.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import dev.nexora.customers.domain.model.Cpf;

class HmacSha256CpfBlindIndexTests {

    private static final Cpf CPF = new Cpf("52998224725");
    private static final Cpf ANOTHER_CPF = new Cpf("11144477735");
    private static final int HMAC_SHA256_LENGTH_BYTES = 32;

    private final byte[] pepper = TestSecrets.randomKey();
    private final HmacSha256CpfBlindIndex blindIndex = new HmacSha256CpfBlindIndex(pepper);

    @Test
    void sameCpfWithSamePepperAlwaysGivesTheSameHash() {
        HmacSha256CpfBlindIndex anotherInstance = new HmacSha256CpfBlindIndex(pepper.clone());

        assertThat(blindIndex.hash(CPF))
                .isEqualTo(blindIndex.hash(CPF))
                .isEqualTo(anotherInstance.hash(CPF));
    }

    @Test
    void differentCpfsGiveDifferentHashes() {
        assertThat(blindIndex.hash(CPF)).isNotEqualTo(blindIndex.hash(ANOTHER_CPF));
    }

    @Test
    void cpfsSharingTheLastFiveDigitsGiveDifferentHashes() {
        Cpf sameLastFive = new Cpf("10004824725");

        assertThat(blindIndex.hash(CPF)).isNotEqualTo(blindIndex.hash(sameLastFive));
    }

    @Test
    void sameCpfWithAnotherPepperGivesAnotherHash() {
        HmacSha256CpfBlindIndex withAnotherPepper = new HmacSha256CpfBlindIndex(TestSecrets.randomKey());

        assertThat(blindIndex.hash(CPF)).isNotEqualTo(withAnotherPepper.hash(CPF));
    }

    @Test
    void hashHasTheThirtyTwoBytesTheDatabaseCheckRequires() {
        assertThat(blindIndex.hash(CPF)).hasSize(HMAC_SHA256_LENGTH_BYTES);
    }

    @Test
    void laterChangesToThePepperArrayDoNotAffectTheHash() {
        byte[] mutablePepper = TestSecrets.randomKey();
        HmacSha256CpfBlindIndex index = new HmacSha256CpfBlindIndex(mutablePepper);
        byte[] before = index.hash(CPF);

        mutablePepper[0] ^= 1;

        assertThat(index.hash(CPF)).isEqualTo(before);
    }
}
