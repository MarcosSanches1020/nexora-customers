package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Primeiro teste do servico: a aplicacao sobe, conecta num Postgres de verdade
 * (Testcontainers, nunca H2) e o Flyway roda.
 *
 * <p>Prova de que o Flyway rodou: a tabela {@code flyway_schema_history} existe.
 * Ela so nasce quando o Flyway efetivamente migra o banco.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ApplicationBootstrapTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void connectsToPostgres() {
        String product = jdbc.queryForObject("SELECT version()", String.class);

        assertThat(product).startsWith("PostgreSQL");
    }

    @Test
    void flywayCreatesItsSchemaHistoryTable() {
        Boolean exists = jdbc.queryForObject(
                "SELECT to_regclass('flyway_schema_history') IS NOT NULL", Boolean.class);

        assertThat(exists).isTrue();
    }
}
