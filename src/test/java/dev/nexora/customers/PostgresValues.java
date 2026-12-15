package dev.nexora.customers;

import java.sql.Types;

import org.springframework.jdbc.core.SqlParameterValue;

/**
 * Valores para colunas de tipo próprio do Postgres ({@code INET}, {@code JSONB}).
 *
 * <p>O valor vai <b>sem tipo declarado</b>, e o Postgres o interpreta pelo tipo da coluna.
 * É isso que faz o teste provar a coluna: um parâmetro declarado como {@code inet} seria
 * recusado pelo parser do parâmetro mesmo numa coluna {@code TEXT}, e o teste passaria
 * verde com o schema errado (achado por teste de mutação na V2). Uma {@code String} comum
 * também não serve: ela vai como {@code varchar} e falha por "tipo incompatível" antes de
 * o valor ser lido.
 */
final class PostgresValues {

    private PostgresValues() {
    }

    static SqlParameterValue typedByColumn(String literal) {
        return new SqlParameterValue(Types.OTHER, literal);
    }
}
