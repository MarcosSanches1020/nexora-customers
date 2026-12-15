package dev.nexora.customers;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** Sem Keycloak no teste: token de verdade cai aqui e e recusado; o token valido vem do jwt() do spring-security-test. */
@TestConfiguration(proxyBeanMethods = false)
class RejectingJwtDecoderConfiguration {

    @Bean
    JwtDecoder rejectingJwtDecoder() {
        return token -> {
            throw new BadJwtException("assinatura invalida");
        };
    }
}
