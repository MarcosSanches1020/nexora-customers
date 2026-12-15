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
class OutboxTableSchemaTests {

    private static final String TABLE = "outbox";

    @Autowired
    private JdbcTemplate jdbc;

    private SchemaCatalog catalog;

    @BeforeEach
    void readCatalog() {
        catalog = new SchemaCatalog(jdbc);
    }

    @Test
    void hasExactlyTheSevenColumnsWithTypesAndNullability() {
        assertThat(catalog.columnsOf(TABLE)).containsExactly(
                new Column("id", "uuid", null, false),
                new Column("aggregate_type", "character varying", 50, false),
                new Column("aggregate_id", "uuid", null, false),
                new Column("event_type", "character varying", 100, false),
                new Column("payload", "jsonb", null, false),
                new Column("created_at", "timestamp with time zone", null, false),
                new Column("published_at", "timestamp with time zone", null, true));
    }

    @Test
    void idIsThePrimaryKey() {
        assertThat(catalog.primaryKeyOf(TABLE)).containsExactly("id");
    }

    @Test
    void aggregateIdHasNoForeignKeyBecauseTheAggregateTypeVaries() {
        assertThat(catalog.foreignKeysOf(TABLE)).isEmpty();
    }

    @Test
    void createdAtDefaultsToNow() {
        assertThat(catalog.columnDefault(TABLE, "created_at")).isEqualTo("now()");
    }

    @Test
    void publishedAtHasNoDefaultSoEveryNewEventIsPending() {
        assertThat(catalog.columnDefault(TABLE, "published_at")).isNull();
    }

    @Test
    void pendingIndexCoversOnlyUnpublishedEventsInCreationOrder() {
        assertThat(catalog.indexDefinition("outbox_pending_idx")).singleElement()
                .satisfies(definition -> assertThat(definition)
                        .startsWith("CREATE INDEX outbox_pending_idx")
                        .contains("(created_at)")
                        .endsWith("WHERE (published_at IS NULL)"));
    }
}
