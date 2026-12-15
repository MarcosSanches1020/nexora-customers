package dev.nexora.customers;

/**
 * SQLStates do Postgres que os testes de schema conferem. Nome no lugar do código:
 * {@code "23514"} sozinho não diz que regra foi violada.
 */
final class PostgresSqlState {

    static final String NOT_NULL_VIOLATION = "23502";
    static final String FOREIGN_KEY_VIOLATION = "23503";
    static final String UNIQUE_VIOLATION = "23505";
    static final String CHECK_VIOLATION = "23514";
    static final String STRING_TOO_LONG = "22001";
    static final String INVALID_TEXT_REPRESENTATION = "22P02";
    /**
     * Levantado pelo trigger append-only da V2. Nenhuma FK do serviço é {@code ON DELETE
     * RESTRICT}, então este código só aparece quando alguém tenta alterar trilha de auditoria.
     */
    static final String RESTRICT_VIOLATION = "23001";

    private PostgresSqlState() {
    }
}
