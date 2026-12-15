package dev.nexora.customers;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;

/** {@code without} omite a coluna do INSERT, para o Postgres aplicar o default ou acusar o NOT NULL. */
final class TableRow {

    private final String table;
    private final Map<String, Object> values = new LinkedHashMap<>();

    private TableRow(String table) {
        this.table = table;
    }

    static TableRow into(String table) {
        return new TableRow(table);
    }

    TableRow with(String column, Object value) {
        values.put(column, value);
        return this;
    }

    TableRow without(String column) {
        values.remove(column);
        return this;
    }

    UUID insert(JdbcTemplate jdbc) {
        String columns = String.join(", ", values.keySet());
        String placeholders = values.keySet().stream().map(column -> "?").collect(Collectors.joining(", "));
        jdbc.update("INSERT INTO " + table + " (" + columns + ") VALUES (" + placeholders + ")",
                values.values().toArray());
        return (UUID) values.get("id");
    }
}
