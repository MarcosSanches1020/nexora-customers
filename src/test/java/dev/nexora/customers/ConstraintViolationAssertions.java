package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.dao.DataIntegrityViolationException;

/** "Deu erro" não basta: o comando pode falhar por outro motivo (coluna digitada errado) e o teste passar verde. */
final class ConstraintViolationAssertions {

    private ConstraintViolationAssertions() {
    }

    /** Lê a mensagem da {@link SQLException} de origem: a do Spring inclui o SQL, que já contém o nome procurado. */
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
