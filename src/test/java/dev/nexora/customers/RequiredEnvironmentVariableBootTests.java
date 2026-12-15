package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.env.MissingRequiredPropertiesException;
import org.springframework.mock.env.MockEnvironment;

import dev.nexora.customers.infrastructure.config.BlankEnvironmentVariableException;

/** As duas excecoes saem antes de qualquer bean existir: o tipo delas prova que o Postgres nao foi tocado. */
@ExtendWith(OutputCaptureExtension.class)
class RequiredEnvironmentVariableBootTests {

    /** Sem isto o Boot carregaria tambem o config/application.properties de teste, que preenche as duas variaveis. */
    private static final String PRODUCTION_CONFIG_ONLY = "classpath:/application.properties";

    private static final String DB_USER = "CUSTOMERS_DB_USER";
    private static final String DB_PASSWORD = "CUSTOMERS_DB_PASSWORD";
    private static final String ANY_VALUE = "valor-qualquer";

    @Test
    void refusesToStartWithoutDatabaseUser(CapturedOutput output) {
        MockEnvironment environment = productionEnvironment().withProperty(DB_PASSWORD, ANY_VALUE);

        assertThatThrownBy(() -> start(environment))
                .isInstanceOf(MissingRequiredPropertiesException.class);

        assertThat(output).contains("defina " + DB_USER + " no .env.local");
    }

    @Test
    void refusesToStartWithoutDatabasePassword(CapturedOutput output) {
        MockEnvironment environment = productionEnvironment().withProperty(DB_USER, ANY_VALUE);

        assertThatThrownBy(() -> start(environment))
                .isInstanceOf(MissingRequiredPropertiesException.class);

        assertThat(output).contains("defina " + DB_PASSWORD + " no .env.local");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\t"})
    void refusesToStartWithBlankDatabaseUser(String blank, CapturedOutput output) {
        MockEnvironment environment = productionEnvironment()
                .withProperty(DB_USER, blank)
                .withProperty(DB_PASSWORD, ANY_VALUE);

        assertThatThrownBy(() -> start(environment))
                .isInstanceOf(BlankEnvironmentVariableException.class);

        assertThat(output)
                .contains("Variavel de ambiente obrigatoria vazia: " + DB_USER)
                .contains("preencha " + DB_USER + " no .env.local");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\t"})
    void refusesToStartWithBlankDatabasePassword(String blank, CapturedOutput output) {
        MockEnvironment environment = productionEnvironment()
                .withProperty(DB_USER, ANY_VALUE)
                .withProperty(DB_PASSWORD, blank);

        assertThatThrownBy(() -> start(environment))
                .isInstanceOf(BlankEnvironmentVariableException.class);

        assertThat(output)
                .contains("Variavel de ambiente obrigatoria vazia: " + DB_PASSWORD)
                .contains("preencha " + DB_PASSWORD + " no .env.local");
    }

    private static MockEnvironment productionEnvironment() {
        return new MockEnvironment().withProperty("spring.config.location", PRODUCTION_CONFIG_ONLY);
    }

    private static void start(MockEnvironment environment) {
        new SpringApplicationBuilder(CustomersApplication.class)
                .web(WebApplicationType.NONE)
                .environment(environment)
                .run();
    }
}
