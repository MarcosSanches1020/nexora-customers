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

/**
 * Forma da tabela {@code customer_address} criada pela V2 (card da V2; ARQUITETURA.md,
 * "customer_address"; DECISOES.md, "Tipo de endereco").
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CustomerAddressTableSchemaTests {

    private static final String TABLE = "customer_address";

    @Autowired
    private JdbcTemplate jdbc;

    private SchemaCatalog catalog;

    @BeforeEach
    void readCatalog() {
        catalog = new SchemaCatalog(jdbc);
    }

    @Test
    void hasExactlyTheTwelveColumnsWithTypesAndNullability() {
        assertThat(catalog.columnsOf(TABLE)).containsExactly(
                new Column("id", "uuid", null, false),
                new Column("customer_id", "uuid", null, false),
                new Column("zip_code", "character varying", 8, false),
                new Column("address_type", "character varying", 20, false),
                new Column("street", "character varying", 150, false),
                new Column("number", "character varying", 20, false),
                new Column("complement", "character varying", 100, true),
                new Column("district", "character varying", 100, false),
                new Column("city", "character varying", 100, false),
                new Column("state", "character", 2, false),
                new Column("country", "character", 2, false),
                new Column("created_at", "timestamp with time zone", null, false));
    }

    @Test
    void idIsThePrimaryKey() {
        assertThat(catalog.primaryKeyOf(TABLE)).containsExactly("id");
    }

    @Test
    void customerIdIsTheOnlyForeignKeyAndPointsToCustomer() {
        assertThat(catalog.foreignKeysOf(TABLE)).containsExactly(
                new ForeignKey("customer_address_customer_id_fkey", "customer_id", "customer", "id"));
    }

    /**
     * O comportamento (segundo residencial barrado, segundo BILLING aceito) está nos testes
     * de constraint. Aqui fica a forma: único, sobre {@code customer_id}, e parcial - sem o
     * {@code WHERE} ele proibiria o segundo endereço de qualquer tipo.
     */
    @Test
    void oneResidentialPerCustomerIsAPartialUniqueIndexOnCustomerId() {
        assertThat(catalog.indexDefinition("customer_one_residential_idx")).singleElement()
                .satisfies(definition -> assertThat(definition)
                        .startsWith("CREATE UNIQUE INDEX customer_one_residential_idx")
                        .contains("(customer_id)")
                        .contains("WHERE ((address_type)::text = 'RESIDENTIAL'::text)"));
    }

    /**
     * O Postgres não indexa FK sozinho: sem este índice, toda busca por cliente e todo
     * DELETE/UPDATE em {@code customer} varreria a tabela inteira.
     */
    @Test
    void customerIdHasAFullIndexForLookupsByCustomer() {
        assertThat(catalog.indexDefinition("customer_address_customer_id_idx")).singleElement()
                .satisfies(definition -> assertThat(definition)
                        .startsWith("CREATE INDEX customer_address_customer_id_idx")
                        .endsWith("(customer_id)"));
    }
}
