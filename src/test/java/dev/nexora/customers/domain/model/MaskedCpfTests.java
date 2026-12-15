package dev.nexora.customers.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class MaskedCpfTests {

    @Test
    void showsOnlyTheLastFiveDigitsInTheBrazilianMask() {
        assertThat(new MaskedCpf("24725").value()).isEqualTo("***.***.247-25");
    }

    @Test
    void masksACpfWithoutKeepingTheOtherDigits() {
        MaskedCpf masked = MaskedCpf.of(new Cpf("52998224725"));

        assertThat(masked.value()).isEqualTo("***.***.247-25").doesNotContain("529982");
    }

    @Test
    void cpfToStringIsTheSameMask() {
        Cpf cpf = new Cpf("52998224725");

        assertThat(cpf).hasToString(MaskedCpf.of(cpf).value());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"2472", "247250", "2472a", "     "})
    void rejectsAnythingOtherThanFiveDigits(String lastFive) {
        assertThatThrownBy(() -> new MaskedCpf(lastFive)).isInstanceOf(IllegalArgumentException.class);
    }
}
