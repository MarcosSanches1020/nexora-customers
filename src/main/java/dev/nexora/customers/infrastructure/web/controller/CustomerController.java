package dev.nexora.customers.infrastructure.web.controller;

import java.net.URI;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.nexora.customers.application.service.FindCurrentCustomerService;
import dev.nexora.customers.application.service.RegisterCustomerService;
import dev.nexora.customers.infrastructure.config.OpenApiConfiguration;
import dev.nexora.customers.infrastructure.web.dto.request.RegisterCustomerRequest;
import dev.nexora.customers.infrastructure.web.dto.response.CustomerResponse;
import dev.nexora.customers.infrastructure.web.mapper.CustomerWebMapper;
import dev.nexora.customers.infrastructure.web.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/customers")
@Tag(name = "Clientes", description = "Cadastro do cliente logado")
@SecurityRequirement(name = OpenApiConfiguration.BEARER_SCHEME)
public class CustomerController {

    static final URI CURRENT_CUSTOMER = URI.create("/customers/me");

    private final RegisterCustomerService registerCustomer;
    private final FindCurrentCustomerService findCurrentCustomer;
    private final CustomerWebMapper mapper;

    public CustomerController(RegisterCustomerService registerCustomer,
            FindCurrentCustomerService findCurrentCustomer, CustomerWebMapper mapper) {
        this.registerCustomer = registerCustomer;
        this.findCurrentCustomer = findCurrentCustomer;
        this.mapper = mapper;
    }

    @Operation(summary = "Cadastra o usuario logado como cliente",
            description = "Email e identidade (sub) saem do token. O cliente nasce PENDING_KYC.")
    @ApiResponse(responseCode = "201", description = "Cliente criado; Location aponta para /customers/me")
    @ApiResponse(responseCode = "400", description = "Dados invalidos, com errors[{field,message}]",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Sem token, token invalido ou sem as claims sub e email",
            content = @Content)
    @ApiResponse(responseCode = "409", description = "code CUSTOMER_ALREADY_REGISTERED (mesmo usuario) ou "
            + "DOCUMENT_OR_EMAIL_IN_USE (CPF ou email de outra pessoa)",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<CustomerResponse> register(@Parameter(hidden = true) AuthenticatedUser user,
            @Valid @RequestBody RegisterCustomerRequest request) {
        CustomerResponse created = mapper.toResponse(registerCustomer.register(mapper.toCommand(user, request)));
        return ResponseEntity.created(CURRENT_CUSTOMER).body(created);
    }

    @Operation(summary = "Dados do cliente logado", description = "CPF sempre mascarado.")
    @ApiResponse(responseCode = "200", description = "Cliente encontrado")
    @ApiResponse(responseCode = "401", description = "Sem token ou token invalido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Usuario logado ainda nao e cliente",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/me")
    public CustomerResponse currentCustomer(@Parameter(hidden = true) AuthenticatedUser user) {
        return mapper.toResponse(findCurrentCustomer.find(user.subject()));
    }
}
