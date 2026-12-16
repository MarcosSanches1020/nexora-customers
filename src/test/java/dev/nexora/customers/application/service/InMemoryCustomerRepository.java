package dev.nexora.customers.application.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.ProtectedCpf;
import dev.nexora.customers.domain.port.CustomerRepository;

final class InMemoryCustomerRepository implements CustomerRepository {

    record Stored(Customer customer, ProtectedCpf cpf) {
    }

    private final List<Stored> stored = new ArrayList<>();

    @Override
    public void add(Customer customer, ProtectedCpf cpf) {
        stored.add(new Stored(customer, cpf));
    }

    @Override
    public boolean existsByKeycloakSubject(UUID keycloakSubject) {
        return findByKeycloakSubject(keycloakSubject).isPresent();
    }

    @Override
    public Optional<Customer> findByKeycloakSubject(UUID keycloakSubject) {
        return stored.stream().map(Stored::customer)
                .filter(customer -> customer.keycloakSubject().equals(keycloakSubject))
                .findFirst();
    }

    List<Stored> stored() {
        return List.copyOf(stored);
    }
}
