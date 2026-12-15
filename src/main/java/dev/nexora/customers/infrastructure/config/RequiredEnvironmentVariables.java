package dev.nexora.customers.infrastructure.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * Variaveis de ambiente sem as quais o customers nao pode subir.
 *
 * <p>Por que existe: placeholder sem default ({@code ${CUSTOMERS_DB_USER}}) que nao resolve nao
 * quebra o boot; o Spring Boot repassa o texto literal e o erro so aparece la na frente, no
 * Postgres, como {@code password authentication failed for user "${CUSTOMERS_DB_USER}"}.
 *
 * <p>Duas falhas, ambas antes de qualquer bean ser criado:
 * <ul>
 *   <li><b>ausente</b>: declarada como obrigatoria, o proprio Spring confere no inicio do refresh
 *       e lanca {@code MissingRequiredPropertiesException};</li>
 *   <li><b>vazia ou so espacos</b> ({@code CUSTOMERS_DB_USER=}): o Spring a considera resolvida,
 *       entao a conferencia e feita aqui, com {@link BlankEnvironmentVariableException}.</li>
 * </ul>
 * As mensagens para quem roda vem dos FailureAnalyzers deste pacote.
 *
 * <p>Registrado em {@code META-INF/spring.factories}: vale para o {@code main}, para o
 * {@code @SpringBootTest} e para o {@code TestCustomersApplication}.
 */
public class RequiredEnvironmentVariables
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final String[] REQUIRED_VARIABLES = {
            "CUSTOMERS_DB_USER",
            "CUSTOMERS_DB_PASSWORD",
    };

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment environment = context.getEnvironment();
        rejectBlank(environment);
        environment.setRequiredProperties(REQUIRED_VARIABLES);
    }

    /** Ausente (null) nao entra aqui: fica com a checagem de obrigatoria do Spring. */
    private static void rejectBlank(ConfigurableEnvironment environment) {
        List<String> blank = Arrays.stream(REQUIRED_VARIABLES)
                .filter(name -> isDefinedButBlank(environment.getProperty(name)))
                .toList();
        if (!blank.isEmpty()) {
            throw new BlankEnvironmentVariableException(blank);
        }
    }

    private static boolean isDefinedButBlank(String value) {
        return value != null && value.isBlank();
    }
}
