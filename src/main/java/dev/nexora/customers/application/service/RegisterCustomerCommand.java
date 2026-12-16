package dev.nexora.customers.application.service;

import java.util.UUID;

import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.model.PersonalData;

/** keycloakSubject e email vem do token; o resto, do corpo da requisicao. */
public record RegisterCustomerCommand(UUID keycloakSubject, String email, Cpf cpf, PersonalData personalData) {
}
