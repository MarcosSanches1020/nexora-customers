package dev.nexora.customers.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record MoneyResponse(
        @Schema(description = "Valor em centavos", example = "500000") long amountCents,
        @Schema(description = "ISO 4217", example = "BRL") String currency) {
}
