package dev.nexora.customers.infrastructure.web.security;

import java.util.UUID;

/** Quem esta logado, lido do token: nunca do corpo da requisicao. */
public record AuthenticatedUser(UUID subject, String email) {
}
