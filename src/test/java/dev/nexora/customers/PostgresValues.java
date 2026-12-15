package dev.nexora.customers;

import java.sql.Types;

import org.springframework.jdbc.core.SqlParameterValue;

/** Sem tipo declarado o Postgres usa o da coluna; tipo declarado ou {@code String} testariam o parâmetro, não a coluna. */
final class PostgresValues {

    private PostgresValues() {
    }

    static SqlParameterValue typedByColumn(String literal) {
        return new SqlParameterValue(Types.OTHER, literal);
    }
}
