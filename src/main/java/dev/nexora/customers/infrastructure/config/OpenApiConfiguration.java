package dev.nexora.customers.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    public static final String BEARER_SCHEME = "bearer-jwt";
    private static final String TITLE = "NexoraBanking Customers API";
    private static final String CONTRACT_VERSION = "v1";
    private static final String DESCRIPTION =
            "Cadastro de clientes do NexoraBanking: abertura de conta, KYC e dados de contato.";
    private static final String BEARER_DESCRIPTION =
            "Access token do realm nexora do Keycloak. Cole so o token, sem o prefixo Bearer.";

    @Bean
    OpenAPI customersOpenApi() {
        return new OpenAPI()
                .info(new Info().title(TITLE).version(CONTRACT_VERSION).description(DESCRIPTION))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description(BEARER_DESCRIPTION)));
    }
}
