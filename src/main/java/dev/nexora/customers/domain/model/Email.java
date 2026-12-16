package dev.nexora.customers.domain.model;

import java.util.Locale;

import dev.nexora.customers.domain.exception.InvalidCustomerDataException;

/** Normaliza antes de gravar: o banco so aceita email minusculo e sem whitespace (customer_email_normalized_check). */
public record Email(String value) {

    private static final String AT = "@";

    public Email {
        if (value == null) {
            throw new InvalidCustomerDataException("email e obrigatorio");
        }
        value = UnicodeText.stripSpaces(UnicodeText.withoutZeroWidthCharacters(value)).toLowerCase(Locale.ROOT);
        if (value.isEmpty() || UnicodeText.containsSpace(value) || !value.contains(AT)) {
            throw new InvalidCustomerDataException("email invalido");
        }
    }
}
