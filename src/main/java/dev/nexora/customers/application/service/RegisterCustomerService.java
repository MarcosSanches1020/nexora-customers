package dev.nexora.customers.application.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.nexora.customers.domain.exception.CustomerAlreadyRegisteredException;
import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.Email;
import dev.nexora.customers.domain.model.ProtectedCpf;
import dev.nexora.customers.domain.port.CpfBlindIndex;
import dev.nexora.customers.domain.port.CpfCipher;
import dev.nexora.customers.domain.port.CustomerRepository;

@Service
public class RegisterCustomerService {

    private final CustomerRepository customers;
    private final CpfBlindIndex blindIndex;
    private final CpfCipher cipher;
    private final Clock clock;

    public RegisterCustomerService(CustomerRepository customers, CpfBlindIndex blindIndex, CpfCipher cipher,
            Clock clock) {
        this.customers = customers;
        this.blindIndex = blindIndex;
        this.cipher = cipher;
        this.clock = clock;
    }

    /** A consulta previa so escolhe o codigo de erro certo; contra corrida quem garante e a constraint do banco. */
    @Transactional
    public Customer register(RegisterCustomerCommand command) {
        if (customers.existsByKeycloakSubject(command.keycloakSubject())) {
            throw new CustomerAlreadyRegisteredException();
        }
        Customer customer = Customer.register(command.keycloakSubject(), new Email(command.email()),
                command.cpf(), command.personalData(), now());
        customers.add(customer, new ProtectedCpf(blindIndex.hash(command.cpf()), cipher.encrypt(command.cpf())));
        return customer;
    }

    /** Postgres guarda microssegundos: o 201 e o GET seguinte mostram o mesmo instante. */
    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
