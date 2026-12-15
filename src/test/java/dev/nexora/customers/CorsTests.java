package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CorsTests {

    private static final String FRONT_ORIGIN = "http://localhost:8100";
    private static final String UNLISTED_ORIGIN = "http://localhost:9999";
    private static final String EXISTING_ENDPOINT = "/v3/api-docs";

    @Autowired
    private MockMvcTester mvc;

    @Test
    void preflightFromFrontOriginIsAllowed() {
        MvcTestResult response = preflightFrom(FRONT_ORIGIN);

        assertThat(response).hasStatusOk()
                .headers().hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT_ORIGIN);
    }

    @Test
    void preflightFromUnlistedOriginIsNotAllowed() {
        MvcTestResult response = preflightFrom(UNLISTED_ORIGIN);

        assertThat(response).hasStatus(HttpStatus.FORBIDDEN)
                .headers().doesNotContainHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    private MvcTestResult preflightFrom(String origin) {
        return mvc.options().uri(EXISTING_ENDPOINT)
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.GET.name())
                .exchange();
    }
}
