package dev.nexora.customers;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

/** Sem entidade JPA, {@code ddl-auto=validate} não confere nada: quem segura o schema são estes testes. */
final class SchemaCatalog {

    record Column(String name, String type, Integer maxLength, boolean nullable) {
    }

    record ForeignKey(String name, String column, String referencedTable, String referencedColumn) {
    }

    private final JdbcTemplate jdbc;

    SchemaCatalog(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<Column> columnsOf(String table) {
        return jdbc.query("""
                SELECT column_name, data_type, character_maximum_length, is_nullable
                  FROM information_schema.columns
                 WHERE table_schema = current_schema() AND table_name = ?
                 ORDER BY ordinal_position
                """,
                (rs, rowNum) -> new Column(
                        rs.getString("column_name"),
                        rs.getString("data_type"),
                        rs.getObject("character_maximum_length", Integer.class),
                        "YES".equals(rs.getString("is_nullable"))),
                table);
    }

    String columnDefault(String table, String column) {
        return jdbc.queryForObject("""
                SELECT column_default
                  FROM information_schema.columns
                 WHERE table_schema = current_schema() AND table_name = ? AND column_name = ?
                """, String.class, table, column);
    }

    List<String> primaryKeyOf(String table) {
        return jdbc.queryForList("""
                SELECT a.attname
                  FROM pg_index i
                  JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY (i.indkey)
                 WHERE i.indrelid = ?::regclass AND i.indisprimary
                """, String.class, table);
    }

    /** Só FKs de uma coluna: é o que o schema do serviço usa. */
    List<ForeignKey> foreignKeysOf(String table) {
        return jdbc.query("""
                SELECT c.conname, a.attname, c.confrelid::regclass::text AS referenced_table,
                       ra.attname AS referenced_column
                  FROM pg_constraint c
                  JOIN pg_attribute a  ON a.attrelid = c.conrelid   AND a.attnum = c.conkey[1]
                  JOIN pg_attribute ra ON ra.attrelid = c.confrelid AND ra.attnum = c.confkey[1]
                 WHERE c.conrelid = ?::regclass AND c.contype = 'f'
                """,
                (rs, rowNum) -> new ForeignKey(
                        rs.getString("conname"),
                        rs.getString("attname"),
                        rs.getString("referenced_table"),
                        rs.getString("referenced_column")),
                table);
    }

    List<String> indexDefinition(String indexName) {
        return jdbc.queryForList("""
                SELECT pg_get_indexdef(c.oid)
                  FROM pg_class c
                 WHERE c.relkind = 'i' AND c.relname = ?
                """, String.class, indexName);
    }

    /** Índice de expressão guarda 0 em {@code indkey}, então só conta índice sobre a coluna crua. */
    int plainUniqueIndexesOn(String table, String column) {
        Integer count = jdbc.queryForObject("""
                SELECT count(*)
                  FROM pg_index i
                  JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY (i.indkey)
                 WHERE i.indrelid = ?::regclass
                   AND i.indisunique AND NOT i.indisprimary
                   AND a.attname = ?
                """, Integer.class, table, column);
        return count == null ? 0 : count;
    }
}
