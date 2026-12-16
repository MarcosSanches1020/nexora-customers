package dev.nexora.customers;

import static dev.nexora.customers.ConstraintViolationAssertions.assertViolation;
import static dev.nexora.customers.PostgresSqlState.CHECK_VIOLATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import dev.nexora.customers.domain.exception.CustomerAlreadyRegisteredException;
import dev.nexora.customers.domain.exception.DocumentOrEmailInUseException;
import dev.nexora.customers.domain.model.Address;
import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.Email;
import dev.nexora.customers.domain.model.Money;
import dev.nexora.customers.domain.model.PersonalData;
import dev.nexora.customers.domain.model.ProtectedCpf;
import dev.nexora.customers.domain.port.CpfBlindIndex;
import dev.nexora.customers.domain.port.CpfCipher;
import dev.nexora.customers.domain.port.CustomerRepository;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class CustomerRepositoryTests {

    private static final byte[] TOO_SHORT_FOR_HMAC_SHA256 = {1, 2, 3};

    @Autowired
    private CustomerRepository repository;

    @Autowired
    private CpfBlindIndex blindIndex;

    @Autowired
    private CpfCipher cipher;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void readsBackTheRegisteredCustomerBySubject() {
        Customer customer = add(UUID.randomUUID(), uniqueEmail(), randomCpf());

        assertThat(repository.findByKeycloakSubject(customer.keycloakSubject())).contains(customer);
        assertThat(repository.existsByKeycloakSubject(customer.keycloakSubject())).isTrue();
    }

    @Test
    void findsNothingForASubjectThatIsNotACustomer() {
        UUID notACustomer = UUID.randomUUID();

        assertThat(repository.findByKeycloakSubject(notACustomer)).isEmpty();
        assertThat(repository.existsByKeycloakSubject(notACustomer)).isFalse();
    }

    @Test
    void storesTheCpfOnlyAsCiphertextBlindIndexAndLastFive() {
        Cpf cpf = randomCpf();
        Customer customer = add(UUID.randomUUID(), uniqueEmail(), cpf);

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT document_hash, document_encrypted, document_last_five FROM customer WHERE id = ?",
                customer.id());

        assertThat((byte[]) row.get("document_hash")).isEqualTo(blindIndex.hash(cpf));
        assertThat(cipher.decrypt((byte[]) row.get("document_encrypted"))).isEqualTo(cpf);
        assertThat(row.get("document_last_five")).isEqualTo(cpf.lastFive());
        assertThat(new String((byte[]) row.get("document_encrypted"), StandardCharsets.ISO_8859_1))
                .doesNotContain(cpf.digits());
    }

    @Test
    void storesTheRegistrationAddressAsResidentialInBrazil() {
        Customer customer = add(UUID.randomUUID(), uniqueEmail(), randomCpf());

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT address_type, country FROM customer_address WHERE customer_id = ?", customer.id());

        assertThat(row).containsEntry("address_type", "RESIDENTIAL").containsEntry("country", "BR");
    }

    @Test
    void sameSubjectTwiceIsAlreadyRegistered() {
        UUID subject = UUID.randomUUID();
        add(subject, uniqueEmail(), randomCpf());

        assertThatThrownBy(() -> add(subject, uniqueEmail(), randomCpf()))
                .isInstanceOf(CustomerAlreadyRegisteredException.class);
    }

    @Test
    void emailOfAnotherCustomerIsInUseRegardlessOfCase() {
        String email = uniqueEmail();
        add(UUID.randomUUID(), email, randomCpf());

        assertThatThrownBy(() -> add(UUID.randomUUID(), email.toUpperCase(Locale.ROOT), randomCpf()))
                .isInstanceOf(DocumentOrEmailInUseException.class);
    }

    @Test
    void cpfOfAnotherCustomerIsInUse() {
        Cpf cpf = randomCpf();
        add(UUID.randomUUID(), uniqueEmail(), cpf);

        assertThatThrownBy(() -> add(UUID.randomUUID(), uniqueEmail(), cpf))
                .isInstanceOf(DocumentOrEmailInUseException.class);
    }

    @Test
    void violationOfAnyOtherConstraintIsNotDisguisedAsConflict() {
        Cpf cpf = randomCpf();
        Customer customer = newCustomer(UUID.randomUUID(), uniqueEmail(), cpf);
        ProtectedCpf corrupted = new ProtectedCpf(TOO_SHORT_FOR_HMAC_SHA256, cipher.encrypt(cpf));

        assertViolation(() -> repository.add(customer, corrupted),
                DataIntegrityViolationException.class, CHECK_VIOLATION, "customer_document_hash_length_check");
    }

    private Customer add(UUID subject, String email, Cpf cpf) {
        Customer customer = newCustomer(subject, email, cpf);
        repository.add(customer, new ProtectedCpf(blindIndex.hash(cpf), cipher.encrypt(cpf)));
        return customer;
    }

    private static Cpf randomCpf() {
        return new Cpf(CpfSamples.randomValidCpf());
    }

    private static String uniqueEmail() {
        return "ana+" + UUID.randomUUID() + "@x.com";
    }

    private static Customer newCustomer(UUID subject, String email, Cpf cpf) {
        return Customer.register(subject, new Email(email), cpf,
                new PersonalData("Ana Souza", LocalDate.of(1990, 5, 20), "+5511987654321",
                        new Money(500_000L, "BRL"),
                        new Address("01310100", "Av. Paulista", "1000", "apto 12", "Bela Vista", "Sao Paulo", "SP")),
                Instant.now().truncatedTo(ChronoUnit.MICROS));
    }
}
