package dev.nexora.customers;

import static dev.nexora.customers.CustomerRequests.CURRENT_CUSTOMER;
import static dev.nexora.customers.CustomerRequests.register;
import static dev.nexora.customers.CustomerRequests.tokenOf;
import static dev.nexora.customers.CustomerRequests.uniqueEmail;
import static dev.nexora.customers.CustomerRequests.validBody;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@Import({TestcontainersConfiguration.class, RejectingJwtDecoderConfiguration.class})
@SpringBootTest
@AutoConfigureMockMvc
class CustomerApiTests {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void registersTheLoggedUserAndPointsLocationToTheCurrentCustomer() {
        UUID subject = UUID.randomUUID();
        String email = uniqueEmail();

        MvcTestResult response = register(mvc, tokenOf(subject, email), validBody(CpfSamples.randomValidCpf()));

        assertThat(response).hasStatus(HttpStatus.CREATED).headers().hasValue(HttpHeaders.LOCATION, CURRENT_CUSTOMER);
        assertThat(response).bodyJson().extractingPath("$.status").isEqualTo("PENDING_KYC");
        assertThat(response).bodyJson().extractingPath("$.email").isEqualTo(email);
        assertThat(response).bodyJson().extractingPath("$.monthlyIncome.amountCents").isEqualTo(500000);
        assertThat(response).bodyJson().extractingPath("$.address.zipCode").isEqualTo("01310100");
        assertThat(response).bodyJson().extractingPath("$.createdAt").isNotNull();
        assertThat(customersWithSubject(subject)).isOne();
    }

    @Test
    void responseShowsOnlyTheMaskedCpf() {
        String cpf = CpfSamples.randomValidCpf();

        MvcTestResult response = register(mvc, tokenOf(UUID.randomUUID(), uniqueEmail()), validBody(cpf));

        assertThat(response).bodyJson().extractingPath("$.cpfMasked")
                .isEqualTo("***.***." + cpf.substring(6, 9) + "-" + cpf.substring(9));
        assertThat(response).bodyText().doesNotContain(cpf);
    }

    @Test
    void emailAndSubjectComeFromTheTokenEvenWhenTheBodyTriesToSetThem() {
        UUID subject = UUID.randomUUID();
        String tokenEmail = uniqueEmail();
        String bodyWithIdentity = validBody(CpfSamples.randomValidCpf()).replaceFirst("\\{",
                "{ \"email\": \"intruso@x.com\", \"keycloakSubject\": \"" + UUID.randomUUID() + "\",");

        MvcTestResult response = register(mvc, tokenOf(subject, tokenEmail), bodyWithIdentity);

        assertThat(response).hasStatus(HttpStatus.CREATED);
        assertThat(response).bodyJson().extractingPath("$.email").isEqualTo(tokenEmail);
        assertThat(customersWithSubject(subject)).isOne();
    }

    @Test
    void storesTheTokenEmailNormalized() {
        String email = uniqueEmail();

        MvcTestResult response = register(mvc, tokenOf(UUID.randomUUID(), " " + email.toUpperCase() + " "),
                validBody(CpfSamples.randomValidCpf()));

        assertThat(response).bodyJson().extractingPath("$.email").isEqualTo(email);
    }

    @Test
    void secondRegistrationOfTheSameUserIsConflictAndCreatesNothing() {
        UUID subject = UUID.randomUUID();
        String email = uniqueEmail();
        String body = validBody(CpfSamples.randomValidCpf());
        register(mvc, tokenOf(subject, email), body);

        MvcTestResult response = register(mvc, tokenOf(subject, email), body);

        assertThat(response).hasStatus(HttpStatus.CONFLICT);
        assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("CUSTOMER_ALREADY_REGISTERED");
        assertThat(customersWithSubject(subject)).isOne();
    }

    @Test
    void emailAlreadyUsedByAnotherCustomerIsConflictAndCreatesNothing() {
        String email = uniqueEmail();
        register(mvc, tokenOf(UUID.randomUUID(), email), validBody(CpfSamples.randomValidCpf()));
        UUID anotherSubject = UUID.randomUUID();

        MvcTestResult response = register(mvc, tokenOf(anotherSubject, email.toUpperCase()),
                validBody(CpfSamples.randomValidCpf()));

        assertThat(response).hasStatus(HttpStatus.CONFLICT);
        assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("DOCUMENT_OR_EMAIL_IN_USE");
        assertThat(customersWithSubject(anotherSubject)).isZero();
    }

    @Test
    void cpfAlreadyUsedByAnotherCustomerIsConflictWithTheSameCodeAsEmail() {
        String cpf = CpfSamples.randomValidCpf();
        register(mvc, tokenOf(UUID.randomUUID(), uniqueEmail()), validBody(cpf));
        UUID anotherSubject = UUID.randomUUID();

        MvcTestResult response = register(mvc, tokenOf(anotherSubject, uniqueEmail()), validBody(cpf));

        assertThat(response).hasStatus(HttpStatus.CONFLICT);
        assertThat(response).bodyJson().extractingPath("$.code").isEqualTo("DOCUMENT_OR_EMAIL_IN_USE");
        assertThat(customersWithSubject(anotherSubject)).isZero();
    }

    @Test
    void invalidCpfIsBadRequestOnTheCpfField() {
        MvcTestResult response = register(mvc, tokenOf(UUID.randomUUID(), uniqueEmail()), validBody("52998224715"));

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(response).bodyJson().extractingPath("$.errors[0].field").isEqualTo("cpf");
        assertThat(response).bodyJson().extractingPath("$.errors[0].message").asString()
                .contains("digito verificador");
    }

    @Test
    void everyInvalidFieldIsListedWithItsPath() {
        String body = validBody("123")
                .replace("+5511987654321", "11987654321")
                .replace("\"01310100\"", "\"01310-100\"")
                .replace("\"SP\"", "\"sp\"")
                .replace("500000", "-1")
                .replace("\"BRL\"", "\"real\"")
                .replace("1990-05-20", "2999-01-01")
                .replace("\"Ana Souza\"", "\"   \"");

        MvcTestResult response = register(mvc, tokenOf(UUID.randomUUID(), uniqueEmail()), body);

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(response).bodyJson().extractingPath("$.errors[*].field").asArray().containsExactlyInAnyOrder(
                "cpf", "phone", "address.zipCode", "address.state", "monthlyIncome.amountCents",
                "monthlyIncome.currency", "birthDate", "fullName");
    }

    @Test
    void missingFieldsAreListedAsRequired() {
        MvcTestResult response = register(mvc, tokenOf(UUID.randomUUID(), uniqueEmail()), "{}");

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(response).bodyJson().extractingPath("$.errors[*].field").asArray().containsExactlyInAnyOrder(
                "fullName", "cpf", "birthDate", "phone", "monthlyIncome", "address");
    }

    @Test
    void unreadableValueIsBadRequestOnItsField() {
        String body = validBody(CpfSamples.randomValidCpf()).replace("1990-05-20", "1990-13-45");

        MvcTestResult response = register(mvc, tokenOf(UUID.randomUUID(), uniqueEmail()), body);

        assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(response).bodyJson().extractingPath("$.errors[0].field").isEqualTo("birthDate");
    }

    @Test
    void tokenWithoutEmailIsUnauthorizedAndCreatesNothing() {
        UUID subject = UUID.randomUUID();

        MvcTestResult response = mvc.post().uri(CustomerRequests.CUSTOMERS)
                .with(jwt().jwt(token -> token.subject(subject.toString())))
                .contentType("application/json").content(validBody(CpfSamples.randomValidCpf())).exchange();

        assertThat(response).hasStatus(HttpStatus.UNAUTHORIZED)
                .headers().containsHeader(HttpHeaders.WWW_AUTHENTICATE);
        assertThat(customersWithSubject(subject)).isZero();
    }

    @Test
    void currentCustomerReturnsTheRegisteredDataWithMaskedCpf() {
        UUID subject = UUID.randomUUID();
        String email = uniqueEmail();
        String cpf = CpfSamples.randomValidCpf();
        register(mvc, tokenOf(subject, email), validBody(cpf));

        MvcTestResult response = mvc.get().uri(CURRENT_CUSTOMER).with(tokenOf(subject, email)).exchange();

        assertThat(response).hasStatusOk();
        assertThat(response).bodyJson().extractingPath("$.email").isEqualTo(email);
        assertThat(response).bodyJson().extractingPath("$.fullName").isEqualTo("Ana Souza");
        assertThat(response).bodyJson().extractingPath("$.address.city").isEqualTo("São Paulo");
        assertThat(response).bodyJson().extractingPath("$.cpfMasked").asString().startsWith("***.***.");
        assertThat(response).bodyText().doesNotContain(cpf);
    }

    @Test
    void currentCustomerIsNotFoundWhileTheUserHasNotRegistered() {
        MvcTestResult response = mvc.get().uri(CURRENT_CUSTOMER).with(tokenOf(UUID.randomUUID(), uniqueEmail()))
                .exchange();

        assertThat(response).hasStatus(HttpStatus.NOT_FOUND);
    }

    private int customersWithSubject(UUID subject) {
        return jdbc.queryForObject("SELECT count(*) FROM customer WHERE keycloak_subject = ?", Integer.class, subject);
    }
}
