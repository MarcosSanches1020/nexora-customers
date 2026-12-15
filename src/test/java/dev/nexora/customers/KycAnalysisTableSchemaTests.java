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
 * Forma da tabela {@code kyc_analysis} criada pela V2 (card da V2; ARQUITETURA.md,
 * "kyc_analysis"; DECISOES.md, "KYC automatico").
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class KycAnalysisTableSchemaTests {

    private static final String TABLE = "kyc_analysis";

    @Autowired
    private JdbcTemplate jdbc;

    private SchemaCatalog catalog;

    @BeforeEach
    void readCatalog() {
        catalog = new SchemaCatalog(jdbc);
    }

    @Test
    void hasExactlyTheSixColumnsWithTypesAndNullability() {
        assertThat(catalog.columnsOf(TABLE)).containsExactly(
                new Column("id", "uuid", null, false),
                new Column("customer_id", "uuid", null, false),
                new Column("result", "character varying", 20, false),
                new Column("reason", "character varying", 200, false),
                new Column("rules_applied", "jsonb", null, false),
                new Column("analyzed_at", "timestamp with time zone", null, false));
    }

    @Test
    void idIsThePrimaryKey() {
        assertThat(catalog.primaryKeyOf(TABLE)).containsExactly("id");
    }

    @Test
    void customerIdIsTheOnlyForeignKeyAndPointsToCustomer() {
        assertThat(catalog.foreignKeysOf(TABLE)).containsExactly(
                new ForeignKey("kyc_analysis_customer_id_fkey", "customer_id", "customer", "id"));
    }

    /**
     * O Postgres não indexa FK sozinho: sem este índice, toda busca por cliente e todo
     * DELETE/UPDATE em {@code customer} varreria a tabela inteira.
     */
    @Test
    void customerIdHasAFullIndexForLookupsByCustomer() {
        assertThat(catalog.indexDefinition("kyc_analysis_customer_id_idx")).singleElement()
                .satisfies(definition -> assertThat(definition)
                        .startsWith("CREATE INDEX kyc_analysis_customer_id_idx")
                        .endsWith("(customer_id)"));
    }
}
