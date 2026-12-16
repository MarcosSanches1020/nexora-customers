package dev.nexora.customers;

import static dev.nexora.customers.CustomerRequests.CURRENT_CUSTOMER;
import static dev.nexora.customers.CustomerRequests.CUSTOMERS;
import static dev.nexora.customers.CustomerRequests.validBody;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@Import({TestcontainersConfiguration.class, RejectingJwtDecoderConfiguration.class})
@SpringBootTest
@AutoConfigureMockMvc
class CustomerApiSecurityTests {

    private static final String FRONT_ORIGIN = "http://localhost:8100";

    @Autowired
    private MockMvcTester mvc;

    @Test
    void registeringWithoutTokenIsUnauthorized() {
        MvcTestResult response = mvc.post().uri(CUSTOMERS).contentType(MediaType.APPLICATION_JSON)
                .content(validBody(CpfSamples.randomValidCpf())).exchange();

        assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void currentCustomerWithoutTokenIsUnauthorized() {
        assertThat(mvc.get().uri(CURRENT_CUSTOMER).exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenThatFailsValidationIsUnauthorized() {
        MvcTestResult response = mvc.get().uri(CURRENT_CUSTOMER)
                .header(HttpHeaders.AUTHORIZATION, "Bearer eyJhbGciOiJSUzI1NiJ9.e30.assinatura").exchange();

        assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED)
                .headers().containsHeader(HttpHeaders.WWW_AUTHENTICATE);
    }

    @Test
    void frontOriginMayPostWithTheBearerToken() {
        MvcTestResult response = mvc.options().uri(CUSTOMERS)
                .header(HttpHeaders.ORIGIN, FRONT_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.POST.name())
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization, content-type")
                .exchange();

        assertThat(response).hasStatusOk()
                .headers().hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT_ORIGIN);
    }

    @Test
    void openApiDeclaresTheBearerSchemeAndBothEndpointsRequireIt() {
        MvcTestResult response = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(response).hasStatusOk();
        assertThat(response).bodyJson().extractingPath("$.components.securitySchemes.bearer-jwt.scheme")
                .isEqualTo("bearer");
        assertThat(response).bodyJson().extractingPath("$.paths['/customers'].post.security[0]")
                .asMap().containsKey("bearer-jwt");
        assertThat(response).bodyJson().extractingPath("$.paths['/customers/me'].get.security[0]")
                .asMap().containsKey("bearer-jwt");
    }

    @Test
    void openApiDoesNotExposeTheAuthenticatedUserAsAParameter() {
        MvcTestResult response = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(response).bodyText().doesNotContain("AuthenticatedUser");
    }
}
