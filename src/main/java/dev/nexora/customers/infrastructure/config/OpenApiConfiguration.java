package dev.nexora.customers.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

    private static final String TITLE = "NexoraBanking Customers API";
    private static final String CONTRACT_VERSION = "v1";
    private static final String DESCRIPTION =
            "Cadastro de clientes do NexoraBanking: abertura de conta, KYC e dados de contato.";

    @Bean
    OpenAPI customersOpenApi() {
        return new OpenAPI().info(new Info()
                .title(TITLE)
                .version(CONTRACT_VERSION)
                .description(DESCRIPTION));
    }
}
