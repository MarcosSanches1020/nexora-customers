package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Forma da tabela {@code customer} criada pela V1 (card "Criar migration V1 da tabela
 * customer"; DECISOES.md, "Tabela customer: nulidade e email" e "CPF: blind index").
 *
 * <p>Os itens "{@code \d customer} mostra..." do DoD viram asserções sobre o catálogo
 * ({@code information_schema}, {@code pg_index}). Não há entidade JPA nesta etapa, então
 * {@code ddl-auto=validate} não confere nada: quem segura o schema é este teste.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CustomerTableSchemaTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void flywayAppliesV1Successfully() {
        List<Map<String, Object>> history = jdbc.queryForList(
                "SELECT version, success FROM flyway_schema_history WHERE version = '1'");

        assertThat(history).singleElement()
                .satisfies(row -> assertThat(row.get("success")).isEqualTo(true));
    }

    @Test
    void hasExactlyTheElevenColumnsWithTypesAndNullability() {
        List<Map<String, Object>> columns = jdbc.queryForList("""
                SELECT column_name, data_type, character_maximum_length, is_nullable
                  FROM information_schema.columns
                 WHERE table_schema = current_schema() AND table_name = 'customer'
                 ORDER BY ordinal_position
                """);

        assertThat(columns)
                .extracting(c -> c.get("column_name"), c -> c.get("data_type"),
                        c -> c.get("character_maximum_length"), c -> c.get("is_nullable"))
                .containsExactly(
                        tuple("id", "uuid", null, "NO"),
                        tuple("document_hash", "bytea", null, "NO"),
                        tuple("document_encrypted", "bytea", null, "NO"),
                        tuple("document_last_five", "character", 5, "NO"),
                        tuple("full_name", "character varying", 150, "NO"),
                        tuple("birth_date", "date", null, "NO"),
                        tuple("email", "character varying", 255, "NO"),
                        tuple("phone", "character varying", 20, "YES"),
                        tuple("status", "character varying", 20, "NO"),
                        tuple("created_at", "timestamp with time zone", null, "NO"),
                        tuple("updated_at", "timestamp with time zone", null, "NO"));
    }

    @Test
    void displayColumnIsLastFiveAndLastThreeDoesNotExist() {
        assertThat(columnExists("document_last_five")).isTrue();
        assertThat(columnExists("document_last_three")).isFalse();
    }

    @Test
    void idIsThePrimaryKey() {
        List<String> pkColumns = jdbc.queryForList("""
                SELECT a.attname
                  FROM pg_index i
                  JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY (i.indkey)
                 WHERE i.indrelid = 'customer'::regclass AND i.indisprimary
                """, String.class);

        assertThat(pkColumns).containsExactly("id");
    }

    @Test
    void timestampsDefaultToNow() {
        List<String> defaults = jdbc.queryForList("""
                SELECT column_default
                  FROM information_schema.columns
                 WHERE table_schema = current_schema() AND table_name = 'customer'
                   AND column_name IN ('created_at', 'updated_at')
                """, String.class);

        assertThat(defaults).hasSize(2).allSatisfy(d -> assertThat(d).isEqualTo("now()"));
    }

    @Test
    void emailHasUniqueIndexOnLowerEmail() {
        List<String> definitions = jdbc.queryForList("""
                SELECT pg_get_indexdef(i.indexrelid)
                  FROM pg_index i
                 WHERE i.indrelid = 'customer'::regclass AND i.indisunique
                """, String.class);

        assertThat(definitions).anySatisfy(def -> assertThat(def)
                .startsWith("CREATE UNIQUE INDEX")
                .contains("(lower((email)::text))"));
    }

    @Test
    void emailHasNoPlainUniqueConstraintOrIndex() {
        assertThat(plainUniqueIndexesOn("email")).isZero();
    }

    /** Sonda de controle: a mesma consulta enxerga o UNIQUE simples que existe. */
    @Test
    void documentHashHasPlainUnique() {
        assertThat(plainUniqueIndexesOn("document_hash")).isEqualTo(1);
    }

    private boolean columnExists(String column) {
        Boolean exists = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM information_schema.columns
                     WHERE table_schema = current_schema() AND table_name = 'customer'
                       AND column_name = ?)
                """, Boolean.class, column);
        return Boolean.TRUE.equals(exists);
    }

    /**
     * Índices únicos (inclusive os que sustentam constraint UNIQUE) que usam a coluna
     * crua. Índice de expressão como {@code lower(email)} guarda 0 em {@code indkey}, então
     * não entra na contagem - é exatamente a distinção que o DoD pede.
     */
    private int plainUniqueIndexesOn(String column) {
        Integer count = jdbc.queryForObject("""
                SELECT count(*)
                  FROM pg_index i
                  JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY (i.indkey)
                 WHERE i.indrelid = 'customer'::regclass
                   AND i.indisunique AND NOT i.indisprimary
                   AND a.attname = ?
                """, Integer.class, column);
        return count == null ? 0 : count;
    }
}
