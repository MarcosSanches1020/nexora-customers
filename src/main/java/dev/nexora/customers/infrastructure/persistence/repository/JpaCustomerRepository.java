package dev.nexora.customers.infrastructure.persistence.repository;

import java.util.Optional;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import dev.nexora.customers.domain.exception.CustomerAlreadyRegisteredException;
import dev.nexora.customers.domain.exception.DocumentOrEmailInUseException;
import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.model.ProtectedCpf;
import dev.nexora.customers.domain.port.CustomerRepository;
import dev.nexora.customers.infrastructure.persistence.entity.CustomerAddressEntity;
import dev.nexora.customers.infrastructure.persistence.mapper.CustomerEntityMapper;

@Repository
class JpaCustomerRepository implements CustomerRepository {

    static final String KEYCLOAK_SUBJECT_UNIQUE = "customer_keycloak_subject_key";
    static final String DOCUMENT_HASH_UNIQUE = "customer_document_hash_key";
    static final String EMAIL_UNIQUE = "customer_email_lower_key";

    private final CustomerJpaRepository customers;
    private final CustomerAddressJpaRepository addresses;
    private final CustomerEntityMapper mapper;

    JpaCustomerRepository(CustomerJpaRepository customers, CustomerAddressJpaRepository addresses,
            CustomerEntityMapper mapper) {
        this.customers = customers;
        this.addresses = addresses;
        this.mapper = mapper;
    }

    @Override
    public void add(Customer customer, ProtectedCpf cpf) {
        try {
            customers.saveAndFlush(mapper.toEntity(customer, cpf));
        } catch (DataIntegrityViolationException violation) {
            throw translate(violation);
        }
        addresses.saveAndFlush(mapper.toResidentialAddressEntity(customer));
    }

    @Override
    public boolean existsByKeycloakSubject(UUID keycloakSubject) {
        return customers.existsByKeycloakSubject(keycloakSubject);
    }

    @Override
    public Optional<Customer> findByKeycloakSubject(UUID keycloakSubject) {
        return customers.findByKeycloakSubject(keycloakSubject)
                .map(customer -> mapper.toDomain(customer, residentialAddressOf(customer.getId())));
    }

    private CustomerAddressEntity residentialAddressOf(UUID customerId) {
        return addresses.findByCustomerIdAndAddressType(customerId, CustomerEntityMapper.RESIDENTIAL)
                .orElseThrow(() -> new IllegalStateException("cliente " + customerId + " sem endereco residencial"));
    }

    private static RuntimeException translate(DataIntegrityViolationException violation) {
        return switch (violatedConstraint(violation)) {
            case KEYCLOAK_SUBJECT_UNIQUE -> new CustomerAlreadyRegisteredException();
            case DOCUMENT_HASH_UNIQUE, EMAIL_UNIQUE -> new DocumentOrEmailInUseException();
            case null, default -> violation;
        };
    }

    private static String violatedConstraint(DataIntegrityViolationException violation) {
        for (Throwable cause = violation; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException constraint) {
                return constraint.getConstraintName();
            }
        }
        return null;
    }
}
