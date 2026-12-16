package dev.nexora.customers.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

public record MoneyRequest(

        @Schema(description = "Valor em centavos", example = "500000")
        @NotNull(message = "valor em centavos e obrigatorio")
        @PositiveOrZero(message = "renda mensal nao pode ser negativa")
        Long amountCents,

        @Schema(description = "ISO 4217", example = "BRL")
        @NotNull(message = "moeda e obrigatoria")
        @Pattern(regexp = ISO_4217_CODE, message = "moeda precisa ser um codigo ISO 4217 de 3 letras maiusculas")
        String currency) {

    static final String ISO_4217_CODE = "^[A-Z]{3}$";
}
