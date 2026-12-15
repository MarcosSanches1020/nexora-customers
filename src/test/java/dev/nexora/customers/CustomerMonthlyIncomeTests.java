package dev.nexora.customers;

import static dev.nexora.customers.ConstraintViolationAssertions.assertViolation;
import static dev.nexora.customers.CustomerRows.validCustomer;
import static dev.nexora.customers.PostgresSqlState.CHECK_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.NOT_NULL_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.STRING_TOO_LONG;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class CustomerMonthlyIncomeTests {

    private static final long FIVE_THOUSAND_REAIS_IN_CENTS = 500_000L;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void storesMonthlyIncomeInExactCents() {
        UUID id = validCustomer().with("monthly_income_cents", FIVE_THOUSAND_REAIS_IN_CENTS).insert(jdbc);

        Long incomeCents = jdbc.queryForObject(
                "SELECT monthly_income_cents FROM customer WHERE id = ?", Long.class, id);

        assertThat(incomeCents).isEqualTo(FIVE_THOUSAND_REAIS_IN_CENTS);
    }

    @Test
    void acceptsZeroMonthlyIncome() {
        assertThatCode(() -> validCustomer().with("monthly_income_cents", 0L).insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, Long.MIN_VALUE})
    void rejectsNegativeMonthlyIncome(long incomeCents) {
        assertViolation(() -> validCustomer().with("monthly_income_cents", incomeCents).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_monthly_income_cents_check");
    }

    @Test
    void rejectsCustomerWithoutMonthlyIncome() {
        assertViolation(() -> validCustomer().without("monthly_income_cents").insert(jdbc),
                DataIntegrityViolationException.class, NOT_NULL_VIOLATION,
                "column \"monthly_income_cents\"");
    }

    @Test
    void fillsCurrencyWithBrlWhenOmitted() {
        UUID id = validCustomer().without("monthly_income_currency").insert(jdbc);

        String currency = jdbc.queryForObject(
                "SELECT monthly_income_currency FROM customer WHERE id = ?", String.class, id);

        assertThat(currency).isEqualTo("BRL");
    }

    @Test
    void acceptsCurrencyOtherThanBrl() {
        UUID id = validCustomer().with("monthly_income_currency", "USD").insert(jdbc);

        String currency = jdbc.queryForObject(
                "SELECT monthly_income_currency FROM customer WHERE id = ?", String.class, id);

        assertThat(currency).isEqualTo("USD");
    }

    @Test
    void rejectsIncomeWithoutCurrency() {
        assertViolation(() -> validCustomer().with("monthly_income_currency", null).insert(jdbc),
                DataIntegrityViolationException.class, NOT_NULL_VIOLATION,
                "column \"monthly_income_currency\"");
    }

    /** CHAR(3) só limita o tamanho: {@code 'BR'} viraria {@code 'BR '}. */
    @ParameterizedTest
    @ValueSource(strings = {"brl", "Brl", "BR", "R$", "986", ""})
    void rejectsCurrencyThatIsNotThreeUppercaseLetters(String currency) {
        assertViolation(() -> validCustomer().with("monthly_income_currency", currency).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_monthly_income_currency_check");
    }

    @Test
    void rejectsCurrencyLongerThanThreeCharacters() {
        assertViolation(() -> validCustomer().with("monthly_income_currency", "BRLX").insert(jdbc),
                DataIntegrityViolationException.class, STRING_TOO_LONG, "character(3)");
    }
}
