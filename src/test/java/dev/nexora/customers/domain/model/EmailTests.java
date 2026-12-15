package dev.nexora.customers.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import dev.nexora.customers.domain.exception.InvalidCustomerDataException;

class EmailTests {

    @Test
    void storesTheAddressInLowerCase() {
        assertThat(new Email("Ana.Souza@X.com").value()).isEqualTo("ana.souza@x.com");
    }

    @ParameterizedTest
    @ValueSource(strings = {" ana@x.com ", "\tana@x.com\n", "\u00A0ana@x.com\u2003", "\u200Bana@x.com\uFEFF",
            "ana\u200B@x.com"})
    void removesUnicodeSpacesAtTheEndsAndZeroWidthCharactersAnywhere(String raw) {
        assertThat(new Email(raw).value()).isEqualTo("ana@x.com");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\u200B", "ana x@x.com", "ana\u00A0x@x.com", "ana.x.com"})
    void rejectsBlankAddressesInnerSpacesAndAddressesWithoutAt(String raw) {
        assertThatThrownBy(() -> new Email(raw)).isInstanceOf(InvalidCustomerDataException.class);
    }
}
