package dev.nexora.customers.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import dev.nexora.customers.domain.exception.InvalidCpfException;

class CpfTests {

    private static final String VALID_CPF = "52998224725";

    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "11144477735", "98765432100", "12345678909", "00000000191"})
    void acceptsElevenDigitsWithValidCheckDigits(String digits) {
        Cpf cpf = new Cpf(digits);

        assertThat(cpf.digits()).isEqualTo(digits);
    }

    @ParameterizedTest
    @ValueSource(strings = {"52998224715", "52998224724", "11144477734", "12345678900"})
    void rejectsWrongCheckDigits(String digits) {
        assertThatThrownBy(() -> new Cpf(digits))
                .isInstanceOf(InvalidCpfException.class)
                .hasMessageContaining("digito verificador");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "00000000000", "11111111111", "22222222222", "33333333333", "44444444444",
            "55555555555", "66666666666", "77777777777", "88888888888", "99999999999"})
    void rejectsAllDigitsEqualEvenThoughTheyPassTheCheckDigitMath(String digits) {
        assertThatThrownBy(() -> new Cpf(digits))
                .isInstanceOf(InvalidCpfException.class)
                .hasMessageContaining("digitos iguais");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"5299822472", "529982247250", "529.982.247-25", "5299822472a", " 52998224725"})
    void rejectsAnythingOtherThanExactlyElevenDigits(String input) {
        assertThatThrownBy(() -> new Cpf(input))
                .isInstanceOf(InvalidCpfException.class)
                .hasMessageContaining("11 digitos");
    }

    @ParameterizedTest
    @ValueSource(strings = {"52998224715", "5299822472", "529982247250", "77777777777"})
    void rejectionMessageDoesNotExposeTheInput(String rejected) {
        assertThatThrownBy(() -> new Cpf(rejected))
                .isInstanceOf(InvalidCpfException.class)
                .message()
                .doesNotContain(rejected);
    }

    @Test
    void lastFiveAreTheFinalFiveDigits() {
        Cpf cpf = new Cpf(VALID_CPF);

        assertThat(cpf.lastFive()).isEqualTo("24725");
    }

    @Test
    void toStringShowsOnlyTheMaskedDocument() {
        Cpf cpf = new Cpf(VALID_CPF);

        assertThat(cpf.toString()).isEqualTo("***.***.247-25");
    }

    @Test
    void twoCpfsWithTheSameDigitsAreEqual() {
        assertThat(new Cpf(VALID_CPF))
                .isEqualTo(new Cpf(VALID_CPF))
                .hasSameHashCodeAs(new Cpf(VALID_CPF));
    }
}
