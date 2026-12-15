package dev.nexora.customers.infrastructure.web.dto.request;

import java.time.LocalDate;

import dev.nexora.customers.infrastructure.web.validation.ValidCpf;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados do cliente. Email e identidade vem do token, nao do corpo.")
public record RegisterCustomerRequest(

        @Schema(example = "Ana Souza")
        @NotBlank(message = "nome completo e obrigatorio")
        @Size(max = 150, message = "nome completo tem no maximo 150 caracteres")
        String fullName,

        @Schema(description = "So os 11 digitos, sem mascara", example = "52998224725")
        @NotNull(message = "CPF e obrigatorio")
        @ValidCpf
        String cpf,

        @Schema(example = "1990-05-20")
        @NotNull(message = "data de nascimento e obrigatoria")
        @Past(message = "data de nascimento precisa estar no passado")
        LocalDate birthDate,

        @Schema(description = "Celular brasileiro em E.164", example = "+5511987654321")
        @NotNull(message = "celular e obrigatorio")
        @Pattern(regexp = BRAZILIAN_MOBILE_E164, message = "celular precisa estar em E.164: +55, DDD e 9 digitos")
        String phone,

        @NotNull(message = "renda mensal e obrigatoria")
        @Valid
        MoneyRequest monthlyIncome,

        @NotNull(message = "endereco e obrigatorio")
        @Valid
        AddressRequest address) {

    static final String BRAZILIAN_MOBILE_E164 = "^\\+55[1-9]{2}9[0-9]{8}$";
}
