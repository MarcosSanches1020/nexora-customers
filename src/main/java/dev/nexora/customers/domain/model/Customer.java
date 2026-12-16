package dev.nexora.customers.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Guarda so o CPF mascarado: o documento em claro nao vive no agregado, so na cifra. */
public record Customer(
        UUID id,
        UUID keycloakSubject,
        Email email,
        MaskedCpf cpf,
        PersonalData personalData,
        CustomerStatus status,
        Instant createdAt) {

    public Customer {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(keycloakSubject, "keycloakSubject");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(cpf, "cpf");
        Objects.requireNonNull(personalData, "personalData");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Customer register(UUID keycloakSubject, Email email, Cpf cpf, PersonalData personalData,
            Instant registeredAt) {
        Objects.requireNonNull(cpf, "cpf");
        return new Customer(UUID.randomUUID(), keycloakSubject, email, MaskedCpf.of(cpf), personalData,
                CustomerStatus.PENDING_KYC, registeredAt);
    }
}
