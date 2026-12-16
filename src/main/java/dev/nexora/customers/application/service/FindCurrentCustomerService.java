package dev.nexora.customers.application.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.nexora.customers.domain.exception.CustomerNotFoundException;
import dev.nexora.customers.domain.model.Customer;
import dev.nexora.customers.domain.port.CustomerRepository;

@Service
public class FindCurrentCustomerService {

    private final CustomerRepository customers;

    public FindCurrentCustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    @Transactional(readOnly = true)
    public Customer find(UUID keycloakSubject) {
        return customers.findByKeycloakSubject(keycloakSubject).orElseThrow(CustomerNotFoundException::new);
    }
}
