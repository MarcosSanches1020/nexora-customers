package dev.nexora.customers.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import dev.nexora.customers.domain.exception.InvalidCustomerDataException;

class CustomerTests {

    private static final UUID SUBJECT = UUID.randomUUID();
    private static final Email EMAIL = new Email("ana@x.com");
    private static final Cpf CPF = new Cpf("52998224725");
    private static final Instant REGISTERED_AT = Instant.parse("2026-12-15T21:00:00Z");

    @Test
    void newCustomerWaitsForKyc() {
        Customer customer = Customer.register(SUBJECT, EMAIL, CPF, personalData(), REGISTERED_AT);

        assertThat(customer.status()).isEqualTo(CustomerStatus.PENDING_KYC);
    }

    @Test
    void newCustomerIsLinkedToTheIdentityThatRegisteredIt() {
        Customer customer = Customer.register(SUBJECT, EMAIL, CPF, personalData(), REGISTERED_AT);

        assertThat(customer.keycloakSubject()).isEqualTo(SUBJECT);
        assertThat(customer.email()).isEqualTo(EMAIL);
        assertThat(customer.createdAt()).isEqualTo(REGISTERED_AT);
        assertThat(customer.id()).isNotNull();
    }

    @Test
    void newCustomerKeepsOnlyTheMaskedCpf() {
        Customer customer = Customer.register(SUBJECT, EMAIL, CPF, personalData(), REGISTERED_AT);

        assertThat(customer.cpf().value()).isEqualTo("***.***.247-25");
    }

    @Test
    void rejectsCustomerWithoutKeycloakSubject() {
        assertThatThrownBy(() -> Customer.register(null, EMAIL, CPF, personalData(), REGISTERED_AT))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("keycloakSubject");
    }

    @Test
    void rejectsCustomerWithoutEmail() {
        assertThatThrownBy(() -> Customer.register(SUBJECT, null, CPF, personalData(), REGISTERED_AT))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("email");
    }

    @Test
    void stripsSpacesAroundTheFullName() {
        PersonalData data = personalDataNamed("  Ana Souza\u00A0");

        assertThat(data.fullName()).isEqualTo("Ana Souza");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\t\n", "\u00A0"})
    void rejectsBlankFullName(String fullName) {
        assertThatThrownBy(() -> personalDataNamed(fullName)).isInstanceOf(InvalidCustomerDataException.class);
    }

    @Test
    void acceptsZeroMonthlyIncome() {
        PersonalData data = personalDataEarning(new Money(0L, "BRL"));

        assertThat(data.monthlyIncome().amountCents()).isZero();
    }

    @Test
    void rejectsNegativeMonthlyIncome() {
        assertThatThrownBy(() -> personalDataEarning(new Money(-1L, "BRL")))
                .isInstanceOf(InvalidCustomerDataException.class);
    }

    private static PersonalData personalData() {
        return personalDataNamed("Ana Souza");
    }

    private static PersonalData personalDataNamed(String fullName) {
        return new PersonalData(fullName, LocalDate.of(1990, 5, 20), "+5511987654321",
                new Money(500_000L, "BRL"), address());
    }

    private static PersonalData personalDataEarning(Money income) {
        return new PersonalData("Ana Souza", LocalDate.of(1990, 5, 20), "+5511987654321", income, address());
    }

    private static Address address() {
        return new Address("01310100", "Av. Paulista", "1000", "apto 12", "Bela Vista", "Sao Paulo", "SP");
    }
}
