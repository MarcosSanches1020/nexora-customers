package dev.nexora.customers.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Endereco residencial no Brasil")
public record AddressRequest(

        @Schema(description = "So os 8 digitos, sem mascara", example = "01310100")
        @NotNull(message = "CEP e obrigatorio")
        @Pattern(regexp = EIGHT_DIGITS, message = "CEP precisa ter exatamente 8 digitos, sem mascara")
        String zipCode,

        @Schema(example = "Av. Paulista")
        @NotBlank(message = "logradouro e obrigatorio")
        @Size(max = 150, message = "logradouro tem no maximo 150 caracteres")
        String street,

        @Schema(example = "1000")
        @NotBlank(message = "numero e obrigatorio")
        @Size(max = 20, message = "numero tem no maximo 20 caracteres")
        String number,

        @Schema(example = "apto 12")
        @Size(max = 100, message = "complemento tem no maximo 100 caracteres")
        String complement,

        @Schema(example = "Bela Vista")
        @NotBlank(message = "bairro e obrigatorio")
        @Size(max = 100, message = "bairro tem no maximo 100 caracteres")
        String district,

        @Schema(example = "São Paulo")
        @NotBlank(message = "cidade e obrigatoria")
        @Size(max = 100, message = "cidade tem no maximo 100 caracteres")
        String city,

        @Schema(description = "UF em maiusculas", example = "SP")
        @NotNull(message = "UF e obrigatoria")
        @Pattern(regexp = BRAZILIAN_STATE, message = "UF precisa ter 2 letras maiusculas")
        String state) {

    static final String EIGHT_DIGITS = "^[0-9]{8}$";
    static final String BRAZILIAN_STATE = "^[A-Z]{2}$";
}
