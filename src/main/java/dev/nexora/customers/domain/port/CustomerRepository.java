package dev.nexora.customers.domain.port;

import java.util.Optional;
import java.util.UUID;

import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.ProtectedCpf;

public interface CustomerRepository {

    /** Lanca CustomerAlreadyRegisteredException ou DocumentOrEmailInUseException quando o banco recusa a duplicata. */
    void add(Customer customer, ProtectedCpf cpf);

    boolean existsByKeycloakSubject(UUID keycloakSubject);

    Optional<Customer> findByKeycloakSubject(UUID keycloakSubject);
}
