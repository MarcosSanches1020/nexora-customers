package dev.nexora.customers.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record AddressResponse(
        @Schema(example = "01310100") String zipCode,
        @Schema(example = "Av. Paulista") String street,
        @Schema(example = "1000") String number,
        @Schema(example = "apto 12") String complement,
        @Schema(example = "Bela Vista") String district,
        @Schema(example = "São Paulo") String city,
        @Schema(example = "SP") String state) {
}
