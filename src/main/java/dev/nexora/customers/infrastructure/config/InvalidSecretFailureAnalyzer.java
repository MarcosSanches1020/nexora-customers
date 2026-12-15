package dev.nexora.customers.infrastructure.config;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

public class InvalidSecretFailureAnalyzer extends AbstractFailureAnalyzer<InvalidSecretException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, InvalidSecretException cause) {
        return new FailureAnalysis(
                "Variavel de ambiente com segredo invalido: " + cause.getVariable() + " " + cause.getReason(),
                "gere " + Base64Secret.REQUIRED_LENGTH_BYTES + " bytes aleatorios em Base64, coloque em "
                        + cause.getVariable() + " no .env.local e carregue o arquivo no ambiente antes de subir"
                        + " a aplicacao (ver .env.example).",
                cause);
    }
}
