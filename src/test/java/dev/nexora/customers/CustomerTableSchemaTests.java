package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.nexora.customers.SchemaCatalog.Column;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CustomerTableSchemaTests {

    @Autowired
    private JdbcTemplate jdbc;

    private SchemaCatalog catalog;

    @BeforeEach
    void readCatalog() {
        catalog = new SchemaCatalog(jdbc);
    }

    @Test
    void hasExactlyTheFourteenColumnsWithTypesAndNullability() {
        assertThat(catalog.columnsOf("customer")).containsExactly(
                new Column("id", "uuid", null, false),
                new Column("document_hash", "bytea", null, false),
                new Column("document_encrypted", "bytea", null, false),
                new Column("document_last_five", "character", 5, false),
                new Column("full_name", "character varying", 150, false),
                new Column("birth_date", "date", null, false),
                new Column("email", "character varying", 255, false),
                new Column("phone", "character varying", 20, true),
                new Column("status", "character varying", 20, false),
                new Column("created_at", "timestamp with time zone", null, false),
                new Column("updated_at", "timestamp with time zone", null, false),
                new Column("keycloak_subject", "uuid", null, true),
                new Column("monthly_income_cents", "bigint", null, false),
                new Column("monthly_income_currency", "character", 3, false));
    }

    @Test
    void monthlyIncomeCentsHasNoDefault() {
        assertThat(catalog.columnDefault("customer", "monthly_income_cents")).isNull();
    }

    @Test
    void monthlyIncomeCurrencyDefaultsToBrl() {
        assertThat(catalog.columnDefault("customer", "monthly_income_currency")).isEqualTo("'BRL'::bpchar");
    }

    @Test
    void displayColumnIsLastFiveAndLastThreeDoesNotExist() {
        assertThat(columnExists("document_last_five")).isTrue();
        assertThat(columnExists("document_last_three")).isFalse();
    }

    @Test
    void idIsThePrimaryKey() {
        assertThat(catalog.primaryKeyOf("customer")).containsExactly("id");
    }

    @Test
    void timestampsDefaultToNow() {
        assertThat(catalog.columnDefault("customer", "created_at")).isEqualTo("now()");
        assertThat(catalog.columnDefault("customer", "updated_at")).isEqualTo("now()");
    }

    @Test
    void emailHasUniqueIndexOnLowerEmail() {
        assertThat(catalog.indexDefinition("customer_email_lower_key")).singleElement()
                .satisfies(definition -> assertThat(definition)
                        .startsWith("CREATE UNIQUE INDEX customer_email_lower_key")
                        .contains("(lower((email)::text))"));
    }

    @Test
    void emailHasNoPlainUniqueConstraintOrIndex() {
        assertThat(catalog.plainUniqueIndexesOn("customer", "email")).isZero();
    }

    /** Sonda de controle: a mesma consulta enxerga o UNIQUE simples que existe. */
    @Test
    void documentHashHasPlainUnique() {
        assertThat(catalog.plainUniqueIndexesOn("customer", "document_hash")).isEqualTo(1);
    }

    private boolean columnExists(String column) {
        return catalog.columnsOf("customer").stream().anyMatch(c -> c.name().equals(column));
    }
}
