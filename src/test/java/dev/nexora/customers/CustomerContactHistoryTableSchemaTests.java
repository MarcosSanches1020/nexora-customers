package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.nexora.customers.SchemaCatalog.Column;
import dev.nexora.customers.SchemaCatalog.ForeignKey;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CustomerContactHistoryTableSchemaTests {

    private static final String TABLE = "customer_contact_history";

    @Autowired
    private JdbcTemplate jdbc;

    private SchemaCatalog catalog;

    @BeforeEach
    void readCatalog() {
        catalog = new SchemaCatalog(jdbc);
    }

    @Test
    void hasExactlyTheEightColumnsWithTypesAndNullability() {
        assertThat(catalog.columnsOf(TABLE)).containsExactly(
                new Column("id", "uuid", null, false),
                new Column("customer_id", "uuid", null, false),
                new Column("field", "character varying", 20, false),
                new Column("old_value", "character varying", 255, true),
                new Column("new_value", "character varying", 255, false),
                new Column("changed_at", "timestamp with time zone", null, false),
                new Column("changed_by", "uuid", null, false),
                new Column("source_ip", "inet", null, false));
    }

    @Test
    void idIsThePrimaryKey() {
        assertThat(catalog.primaryKeyOf(TABLE)).containsExactly("id");
    }

    /** {@code changed_by} é o {@code sub} de quem trocou (pode ser gerente), por isso não aponta para {@code customer}. */
    @Test
    void customerIdIsTheOnlyForeignKeyAndChangedByHasNone() {
        assertThat(catalog.foreignKeysOf(TABLE)).containsExactly(
                new ForeignKey("customer_contact_history_customer_id_fkey", "customer_id", "customer", "id"));
    }

    @Test
    void customerIdHasAFullIndexForLookupsByCustomer() {
        assertThat(catalog.indexDefinition("customer_contact_history_customer_id_idx")).singleElement()
                .satisfies(definition -> assertThat(definition)
                        .startsWith("CREATE INDEX customer_contact_history_customer_id_idx")
                        .endsWith("(customer_id)"));
    }
}
