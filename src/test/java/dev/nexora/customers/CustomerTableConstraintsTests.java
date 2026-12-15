package dev.nexora.customers;

import static dev.nexora.customers.ConstraintViolationAssertions.assertViolation;
import static dev.nexora.customers.CustomerRows.HMAC_SHA256_BYTES;
import static dev.nexora.customers.CustomerRows.randomBytes;
import static dev.nexora.customers.CustomerRows.validCustomer;
import static dev.nexora.customers.PostgresSqlState.CHECK_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.NOT_NULL_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.STRING_TOO_LONG;
import static dev.nexora.customers.PostgresSqlState.UNIQUE_VIOLATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class CustomerTableConstraintsTests {

    @Autowired
    private JdbcTemplate jdbc;

    @ParameterizedTest
    @ValueSource(strings = {"PENDING_KYC", "APPROVED", "REJECTED", "SUSPENDED", "CLOSED"})
    void acceptsEveryLifecycleStatus(String status) {
        assertThatCode(() -> validCustomer().with("status", status).insert(jdbc)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"FOO", "pending_kyc", ""})
    void rejectsStatusOutsideTheLifecycle(String status) {
        assertViolation(() -> validCustomer().with("status", status).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION, "customer_status_check");
    }

    @Test
    void storesAndReturnsTheFiveLastDigits() {
        UUID id = validCustomer().with("document_last_five", "78900").insert(jdbc);

        String lastFive = jdbc.queryForObject(
                "SELECT document_last_five FROM customer WHERE id = ?", String.class, id);

        assertThat(lastFive).isEqualTo("78900");
    }

    @ParameterizedTest
    @ValueSource(strings = {"78900", "00000"})
    void acceptsFiveDigitsInLastFive(String lastFive) {
        assertThatCode(() -> validCustomer().with("document_last_five", lastFive).insert(jdbc))
                .doesNotThrowAnyException();
    }

    /** CHAR(5) só limita o tamanho: sem CHECK, letras passariam e {@code '789'} viraria {@code '789  '}. */
    @ParameterizedTest
    @ValueSource(strings = {"ab   ", "789"})
    void rejectsLastFiveThatIsNotFiveDigits(String lastFive) {
        assertViolation(() -> validCustomer().with("document_last_five", lastFive).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_document_last_five_check");
    }

    @Test
    void rejectsMoreThanFiveCharactersInLastFive() {
        assertViolation(() -> validCustomer().with("document_last_five", "789001").insert(jdbc),
                DataIntegrityViolationException.class, STRING_TOO_LONG, "character(5)");
    }

    @Test
    void rejectsSecondCustomerWithSameDocumentHash() {
        byte[] hash = randomBytes(HMAC_SHA256_BYTES);
        validCustomer().with("document_hash", hash).insert(jdbc);

        assertViolation(() -> validCustomer().with("document_hash", hash).insert(jdbc),
                DuplicateKeyException.class, UNIQUE_VIOLATION, "customer_document_hash_key");
    }

    @Test
    void acceptsSecondCustomerWithDifferentDocumentHash() {
        validCustomer().insert(jdbc);

        assertThatCode(() -> validCustomer().insert(jdbc)).doesNotThrowAnyException();
    }

    @Test
    void acceptsDocumentHashWithThirtyTwoBytes() {
        assertThatCode(() -> validCustomer().with("document_hash", randomBytes(HMAC_SHA256_BYTES)).insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 31, 33, 64})
    void rejectsDocumentHashWithOtherLength(int length) {
        assertViolation(() -> validCustomer().with("document_hash", randomBytes(length)).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_document_hash_length_check");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ana", " Ana Souza ", "\tAna\n"})
    void acceptsFullNameWithContent(String fullName) {
        assertThatCode(() -> validCustomer().with("full_name", fullName).insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "     ", "\t", "\n", "\r\n", " \t\n "})
    void rejectsBlankFullName(String fullName) {
        assertViolation(() -> validCustomer().with("full_name", fullName).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_full_name_not_blank_check");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Ana@x.com", "ANA@X.COM",
            " ana@x.com", "ana@x.com ", " ana@x.com ",
            "\tana@x.com", "ana@x.com\t", "\nana@x.com", "ana@x.com\n", "ana@x.com\r\n",
            "ana @x.com", "ana\t@x.com", "ana\n@x.com"})
    void rejectsEmailThatIsNotNormalized(String email) {
        assertViolation(() -> validCustomer().with("email", email).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_email_normalized_check");
    }

    @Test
    void acceptsNormalizedEmail() {
        assertThatCode(() -> validCustomer().with("email", "ana@x.com").insert(jdbc))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsSecondCustomerWithSameEmail() {
        validCustomer().with("email", "ana@x.com").insert(jdbc);

        assertViolation(() -> validCustomer().with("email", "ana@x.com").insert(jdbc),
                DuplicateKeyException.class, UNIQUE_VIOLATION, "customer_email_lower_key");
    }

    /** O CHECK de normalizado barra antes de o índice {@code lower(email)} ser consultado. */
    @Test
    void rejectsSecondCustomerWithSameEmailInDifferentCase() {
        validCustomer().with("email", "ana@x.com").insert(jdbc);

        assertViolation(() -> validCustomer().with("email", "Ana@x.com").insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_email_normalized_check");
    }

    @Test
    void acceptsSecondCustomerWithDifferentEmail() {
        validCustomer().with("email", "ana@x.com").insert(jdbc);

        assertThatCode(() -> validCustomer().with("email", "bia@x.com").insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "email", "full_name", "birth_date", "document_last_five",
            "document_hash", "document_encrypted", "status"})
    void rejectsCustomerWithoutRequiredColumn(String column) {
        assertViolation(() -> validCustomer().without(column).insert(jdbc),
                DataIntegrityViolationException.class, NOT_NULL_VIOLATION,
                "column \"" + column + "\"");
    }

    @Test
    void acceptsCustomerWithoutPhone() {
        UUID id = validCustomer().without("phone").insert(jdbc);

        String phone = jdbc.queryForObject("SELECT phone FROM customer WHERE id = ?", String.class, id);

        assertThat(phone).isNull();
    }

    @Test
    void fillsCreatedAtAndUpdatedAtWithNowWhenOmitted() {
        UUID id = validCustomer().without("created_at").without("updated_at").insert(jdbc);

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT created_at, updated_at, now() AS tx_now FROM customer WHERE id = ?", id);

        // now() é o instante de início da transação; o teste roda numa só transação.
        assertThat(row.get("created_at")).isNotNull().isEqualTo(row.get("tx_now"));
        assertThat(row.get("updated_at")).isNotNull().isEqualTo(row.get("tx_now"));
    }
}
