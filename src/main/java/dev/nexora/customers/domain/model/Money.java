package dev.nexora.customers.domain.model;

import java.util.Objects;

/** Centavos em long, nunca ponto flutuante; o valor nunca anda sem a moeda (ISO 4217). */
public record Money(long amountCents, String currency) {

    public Money {
        Objects.requireNonNull(currency, "currency");
    }
}
