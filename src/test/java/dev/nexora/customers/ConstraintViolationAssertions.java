package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Confere que um comando SQL falhou pela regra certa. "Deu erro" não basta: ele pode
 * falhar por outro motivo (coluna digitada errado, tipo incompatível) e o teste passaria
 * verde pelo motivo errado.
 */
final class ConstraintViolationAssertions {

    private ConstraintViolationAssertions() {
    }

    /**
     * Confere a exceção do Spring, o SQLState e o trecho da mensagem do Postgres que
     * identifica a regra violada (nome da constraint, da coluna ou do tipo). A mensagem
     * lida é a do {@link SQLException} de origem, não a do Spring, que também carrega o SQL.
     */
    static void assertViolation(ThrowingCallable statement,
            Class<? extends DataIntegrityViolationException> springType,
            String sqlState, String identifies) {
        assertThatThrownBy(statement)
                .isInstanceOf(springType)
                .satisfies(error -> {
                    SQLException cause = sqlExceptionIn(error);
                    assertThat(cause.getSQLState()).isEqualTo(sqlState);
                    assertThat(cause.getMessage()).contains(identifies);
                });
    }

    private static SQLException sqlExceptionIn(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql) {
                return sql;
            }
        }
        throw new AssertionError("nenhuma SQLException na cadeia de " + error, error);
    }
}
