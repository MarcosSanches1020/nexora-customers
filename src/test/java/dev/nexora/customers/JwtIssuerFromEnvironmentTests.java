package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "CUSTOMERS_JWT_ISSUER_URI=" + JwtIssuerFromEnvironmentTests.CONFIGURED_ISSUER)
class JwtIssuerFromEnvironmentTests {

    static final String CONFIGURED_ISSUER = "http://keycloak.test/realms/nexora";

    @Autowired
    private Environment environment;

    @Test
    void resourceServerTrustsTheIssuerFromTheEnvironmentVariable() {
        assertThat(environment.getProperty("spring.security.oauth2.resourceserver.jwt.issuer-uri"))
                .isEqualTo(CONFIGURED_ISSUER);
    }
}
