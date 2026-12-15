package dev.nexora.customers.infrastructure.web.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

public record CustomerResponse(
        UUID id,
        @Schema(example = "Ana Souza") String fullName,
        @Schema(example = "ana@x.com") String email,
        @Schema(description = "CPF nunca sai em claro", example = "***.***.247-25") String cpfMasked,
        @Schema(example = "1990-05-20") LocalDate birthDate,
        @Schema(example = "+5511987654321") String phone,
        MoneyResponse monthlyIncome,
        AddressResponse address,
        @Schema(example = "PENDING_KYC") String status,
        @Schema(example = "2026-12-15T21:00:00Z") Instant createdAt) {
}
