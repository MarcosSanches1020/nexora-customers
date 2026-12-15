package dev.nexora.customers.infrastructure.config;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;
import org.springframework.core.env.MissingRequiredPropertiesException;

/**
 * Traduz a falha de {@link RequiredEnvironmentVariables} no relatorio "APPLICATION FAILED TO
 * START" do Spring Boot, dizendo o que fazer em vez de so o que faltou.
 *
 * <p>Toda propriedade obrigatoria do customers e variavel de ambiente carregada do
 * {@code .env.local}; por isso a acao aponta para esse arquivo.
 */
public class MissingEnvironmentVariableFailureAnalyzer
        extends AbstractFailureAnalyzer<MissingRequiredPropertiesException> {

    private static final String NAME_SEPARATOR = ", ";

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, MissingRequiredPropertiesException cause) {
        String missing = String.join(NAME_SEPARATOR, cause.getMissingRequiredProperties());
        return new FailureAnalysis(
                "Variavel de ambiente obrigatoria nao definida: " + missing,
                "defina " + missing + " no .env.local e carregue o arquivo no ambiente antes de subir"
                        + " a aplicacao (ver .env.example).",
                cause);
    }
}
