package dev.nexora.customers.infrastructure.config;

import java.util.List;

/**
 * Variavel obrigatoria definida, mas vazia ou so com espacos ({@code CUSTOMERS_DB_USER=} no
 * {@code .env.local}). O Spring a considera resolvida. Sem esta falha, o driver do Postgres
 * trata usuario vazio como ausente e cai no usuario do sistema operacional: o erro sai como
 * {@code password authentication failed for user "<usuario do SO>"}, apontando para o lugar errado.
 *
 * <p>Carrega so os nomes; a mensagem para quem roda e montada em
 * {@link BlankEnvironmentVariableFailureAnalyzer}.
 */
public class BlankEnvironmentVariableException extends IllegalStateException {

    private final List<String> blankVariables;

    public BlankEnvironmentVariableException(List<String> blankVariables) {
        super(blankVariables.toString());
        this.blankVariables = List.copyOf(blankVariables);
    }

    public List<String> getBlankVariables() {
        return blankVariables;
    }
}
