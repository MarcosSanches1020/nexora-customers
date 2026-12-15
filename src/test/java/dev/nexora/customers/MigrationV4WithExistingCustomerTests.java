package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class MigrationV4WithExistingCustomerTests {

    private static final String VERSION_BEFORE_INCOME = "3";

    @Autowired
    private PostgreSQLContainer postgres;

    @Autowired
    private JdbcTemplate sharedDatabase;

    private DriverManagerDataSource isolatedDatabase;

    @BeforeEach
    void createIsolatedDatabaseMigratedToV3() {
        String name = "v4_regression_" + UUID.randomUUID().toString().replace("-", "");
        sharedDatabase.execute("CREATE DATABASE " + name);
        isolatedDatabase = new DriverManagerDataSource(
                postgres.getJdbcUrl().replace("/" + postgres.getDatabaseName(), "/" + name),
                postgres.getUsername(), postgres.getPassword());
        flywayUpTo(VERSION_BEFORE_INCOME).migrate();
    }

    @Test
    void v4FailsWhenACustomerAlreadyExistsAndTheDatabaseStaysOnV3() {
        CustomerRows.validCustomer()
                .without("monthly_income_cents")
                .without("monthly_income_currency")
                .insert(new JdbcTemplate(isolatedDatabase));

        assertThatThrownBy(() -> flywayToLatest().migrate()).isInstanceOf(FlywayException.class);

        assertThat(flywayToLatest().info().current().getVersion().getVersion()).isEqualTo(VERSION_BEFORE_INCOME);
        assertThat(new SchemaCatalog(new JdbcTemplate(isolatedDatabase)).columnsOf("customer"))
                .extracting(SchemaCatalog.Column::name)
                .doesNotContain("monthly_income_cents", "monthly_income_currency");
    }

    private Flyway flywayUpTo(String version) {
        return Flyway.configure().dataSource(isolatedDatabase).target(version).load();
    }

    private Flyway flywayToLatest() {
        return Flyway.configure().dataSource(isolatedDatabase).load();
    }
}
