package dev.nexora.customers.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MoneyTests {

    @Test
    void keepsTheExactCentsAndTheCurrency() {
        Money money = new Money(500_000L, "BRL");

        assertThat(money.amountCents()).isEqualTo(500_000L);
        assertThat(money.currency()).isEqualTo("BRL");
    }

    @Test
    void rejectsAmountWithoutCurrency() {
        assertThatThrownBy(() -> new Money(100L, null)).isInstanceOf(NullPointerException.class);
    }
}
