package dev.nexora.customers.infrastructure.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("nexora.cors")
record CorsProperties(List<String> allowedOrigins) {

    CorsProperties {
        if (allowedOrigins == null || allowedOrigins.isEmpty()) {
            throw new IllegalArgumentException("nexora.cors.allowed-origins precisa listar ao menos uma origem");
        }
        allowedOrigins = List.copyOf(allowedOrigins);
    }
}
