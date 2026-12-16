package dev.nexora.customers.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.nexora.customers.domain.exception.CustomerAlreadyRegisteredException;
import dev.nexora.customers.domain.model.Address;
import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.Money;
import dev.nexora.customers.domain.model.PersonalData;
import dev.nexora.customers.domain.port.CpfBlindIndex;
import dev.nexora.customers.domain.port.CpfCipher;

class RegisterCustomerServiceTests {

    private static final Instant NOW_WITH_NANOS = Instant.parse("2026-12-15T21:00:00.123456789Z");
    private static final Instant NOW_AS_POSTGRES_STORES = Instant.parse("2026-12-15T21:00:00.123456Z");
    private static final String CPF_DIGITS = "52998224725";
    private static final byte[] FAKE_BLIND_INDEX = "indice".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] FAKE_CIPHERTEXT = "cifra".getBytes(StandardCharsets.US_ASCII);

    private final InMemoryCustomerRepository repository = new InMemoryCustomerRepository();
    private final CpfBlindIndex blindIndex = cpf -> FAKE_BLIND_INDEX;
    private final CpfCipher cipher = new CpfCipher() {
        @Override
        public byte[] encrypt(Cpf cpf) {
            return FAKE_CIPHERTEXT;
        }

        @Override
        public Cpf decrypt(byte[] encrypted) {
            throw new UnsupportedOperationException();
        }
    };
    private final RegisterCustomerService service = new RegisterCustomerService(
            repository, blindIndex, cipher, Clock.fixed(NOW_WITH_NANOS, ZoneOffset.UTC));

    @Test
    void storesTheCpfOnlyAsBlindIndexAndCiphertext() {
        service.register(command(UUID.randomUUID()));

        assertThat(repository.stored()).singleElement().satisfies(stored -> {
            assertThat(stored.cpf().blindIndex()).isEqualTo(FAKE_BLIND_INDEX);
            assertThat(stored.cpf().ciphertext()).isEqualTo(FAKE_CIPHERTEXT);
        });
    }

    @Test
    void registersTheCustomerForTheTokenSubjectAndEmail() {
        UUID subject = UUID.randomUUID();

        Customer customer = service.register(command(subject));

        assertThat(customer.keycloakSubject()).isEqualTo(subject);
        assertThat(customer.email().value()).isEqualTo("ana@x.com");
    }

    @Test
    void registrationInstantHasThePrecisionPostgresStores() {
        Customer customer = service.register(command(UUID.randomUUID()));

        assertThat(customer.createdAt()).isEqualTo(NOW_AS_POSTGRES_STORES);
    }

    @Test
    void rejectsSecondRegistrationOfTheSameSubjectWithoutStoringAnything() {
        UUID subject = UUID.randomUUID();
        service.register(command(subject));

        assertThatThrownBy(() -> service.register(command(subject)))
                .isInstanceOf(CustomerAlreadyRegisteredException.class);
        assertThat(repository.stored()).hasSize(1);
    }

    private static RegisterCustomerCommand command(UUID subject) {
        return new RegisterCustomerCommand(subject, "Ana@X.com", new Cpf(CPF_DIGITS), new PersonalData(
                "Ana Souza", LocalDate.of(1990, 5, 20), "+5511987654321", new Money(500_000L, "BRL"),
                new Address("01310100", "Av. Paulista", "1000", null, "Bela Vista", "Sao Paulo", "SP")));
    }
}
