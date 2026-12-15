package dev.nexora.customers;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Postgres de teste. Mesma imagem do docker-compose do hub: o teste roda contra o
 * mesmo banco que a aplicacao usa (DECISOES.md, "Estrategia de teste: Testcontainers").
 *
 * <p>Uma instancia por contexto Spring; o cache de contexto do Spring faz todas as
 * classes de teste com esta configuracao compartilharem o mesmo container.
 */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

    static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:18-alpine");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(POSTGRES_IMAGE);
    }
}
