package dev.nexora.customers.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.nexora.customers.domain.exception.CustomerNotFoundException;
import dev.nexora.customers.domain.model.Address;
import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.Email;
import dev.nexora.customers.domain.model.Money;
import dev.nexora.customers.domain.model.PersonalData;
import dev.nexora.customers.domain.model.ProtectedCpf;

class FindCurrentCustomerServiceTests {

    private final InMemoryCustomerRepository repository = new InMemoryCustomerRepository();
    private final FindCurrentCustomerService service = new FindCurrentCustomerService(repository);

    @Test
    void returnsTheCustomerLinkedToTheSubject() {
        UUID subject = UUID.randomUUID();
        Customer registered = Customer.register(subject, new Email("ana@x.com"), new Cpf("52998224725"),
                new PersonalData("Ana Souza", LocalDate.of(1990, 5, 20), "+5511987654321",
                        new Money(500_000L, "BRL"),
                        new Address("01310100", "Av. Paulista", "1000", null, "Bela Vista", "Sao Paulo", "SP")),
                Instant.now());
        repository.add(registered, new ProtectedCpf(new byte[0], new byte[0]));

        assertThat(service.find(subject)).isEqualTo(registered);
    }

    @Test
    void subjectWithoutCustomerIsNotFound() {
        assertThatThrownBy(() -> service.find(UUID.randomUUID())).isInstanceOf(CustomerNotFoundException.class);
    }
}
