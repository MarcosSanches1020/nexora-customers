package dev.nexora.customers;

import static dev.nexora.customers.ConstraintViolationAssertions.assertViolation;
import static dev.nexora.customers.PostgresSqlState.CHECK_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.FOREIGN_KEY_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.NOT_NULL_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.STRING_TOO_LONG;
import static dev.nexora.customers.PostgresSqlState.UNIQUE_VIOLATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.time.OffsetDateTime;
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

/**
 * Restrições da tabela {@code customer_address} (V2), exercitadas com INSERT de verdade no
 * Postgres. Cada caso que deve falhar tem um irmão que deve passar. Cada teste roda numa
 * transação que sofre rollback no fim.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class CustomerAddressTableConstraintsTests {

    @Autowired
    private JdbcTemplate jdbc;

    // ---------------------------------------------------------------- address_type (CHECK)

    @ParameterizedTest
    @ValueSource(strings = {"RESIDENTIAL", "BILLING", "COMMERCIAL"})
    void acceptsEveryAddressType(String addressType) {
        assertThatCode(() -> validAddress().with("address_type", addressType).insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"VACATION", "residential", ""})
    void rejectsAddressTypeOutsideTheList(String addressType) {
        assertViolation(() -> validAddress().with("address_type", addressType).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_address_address_type_check");
    }

    // ---------------------------------------------------------------- um residencial por cliente

    @Test
    void rejectsSecondResidentialAddressForTheSameCustomer() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);
        validAddress().with("customer_id", customerId).with("address_type", "RESIDENTIAL").insert(jdbc);

        assertViolation(() -> validAddress()
                        .with("customer_id", customerId).with("address_type", "RESIDENTIAL").insert(jdbc),
                DuplicateKeyException.class, UNIQUE_VIOLATION, "customer_one_residential_idx");
    }

    @Test
    void acceptsSecondBillingAddressForTheSameCustomer() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);
        validAddress().with("customer_id", customerId).with("address_type", "BILLING").insert(jdbc);

        assertThatCode(() -> validAddress()
                        .with("customer_id", customerId).with("address_type", "BILLING").insert(jdbc))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsBillingAddressNextToTheResidentialOne() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);
        validAddress().with("customer_id", customerId).with("address_type", "RESIDENTIAL").insert(jdbc);

        assertThatCode(() -> validAddress()
                        .with("customer_id", customerId).with("address_type", "BILLING").insert(jdbc))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsResidentialAddressForEachOfTwoCustomers() {
        validAddress().with("address_type", "RESIDENTIAL").insert(jdbc);

        assertThatCode(() -> validAddress().with("address_type", "RESIDENTIAL").insert(jdbc))
                .doesNotThrowAnyException();
    }

    // ---------------------------------------------------------------- customer_id (FK)

    @Test
    void acceptsAddressOfExistingCustomer() {
        assertThatCode(() -> validAddress().insert(jdbc)).doesNotThrowAnyException();
    }

    @Test
    void rejectsAddressOfUnknownCustomer() {
        assertViolation(() -> validAddress().with("customer_id", UUID.randomUUID()).insert(jdbc),
                DataIntegrityViolationException.class, FOREIGN_KEY_VIOLATION,
                "customer_address_customer_id_fkey");
    }

    // ---------------------------------------------------------------- number (texto)

    /** {@code number} é texto porque existe endereço sem número e em quilômetro de rodovia. */
    @ParameterizedTest
    @ValueSource(strings = {"s/n", "km 42", "1500"})
    void acceptsNumberThatIsNotAnInteger(String number) {
        assertThatCode(() -> validAddress().with("number", number).insert(jdbc))
                .doesNotThrowAnyException();
    }

    // ---------------------------------------------------------------- zip_code (8 dígitos)

    @Test
    void acceptsZipCodeWithEightDigits() {
        assertThatCode(() -> validAddress().with("zip_code", "01310100").insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0131010", "01310-10", "0131010A", "0131 100", ""})
    void rejectsZipCodeThatIsNotEightDigits(String zipCode) {
        assertViolation(() -> validAddress().with("zip_code", zipCode).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_address_zip_code_check");
    }

    /** A máscara {@code 01310-100} tem 9 caracteres: só dígitos, a aplicação tira o hífen. */
    @Test
    void rejectsMaskedZipCode() {
        assertViolation(() -> validAddress().with("zip_code", "01310-100").insert(jdbc),
                DataIntegrityViolationException.class, STRING_TOO_LONG, "character varying(8)");
    }

    // ---------------------------------------------------------------- state / country (2 letras)

    @ParameterizedTest
    @ValueSource(strings = {"SP", "RJ"})
    void acceptsStateWithTwoUppercaseLetters(String state) {
        assertThatCode(() -> validAddress().with("state", state).insert(jdbc))
                .doesNotThrowAnyException();
    }

    /** CHAR(2) só limita o tamanho: sem CHECK, {@code 'S'} viraria {@code 'S '}. */
    @ParameterizedTest
    @ValueSource(strings = {"sp", "S", "S1", "  "})
    void rejectsStateThatIsNotTwoUppercaseLetters(String state) {
        assertViolation(() -> validAddress().with("state", state).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_address_state_check");
    }

    @ParameterizedTest
    @ValueSource(strings = {"BR", "PT"})
    void acceptsCountryWithTwoUppercaseLetters(String country) {
        assertThatCode(() -> validAddress().with("country", country).insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"br", "B", "B1", "  "})
    void rejectsCountryThatIsNotTwoUppercaseLetters(String country) {
        assertViolation(() -> validAddress().with("country", country).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_address_country_check");
    }

    @Test
    void storesBrazilWhenCountryIsOmitted() {
        UUID id = validAddress().without("country").insert(jdbc);

        String country = jdbc.queryForObject(
                "SELECT country FROM customer_address WHERE id = ?", String.class, id);

        assertThat(country).isEqualTo("BR");
    }

    // ---------------------------------------------------------------- texto obrigatório não vazio

    @ParameterizedTest
    @ValueSource(strings = {"street", "number", "district", "city"})
    void rejectsBlankRequiredText(String column) {
        assertViolation(() -> validAddress().with(column, " \t").insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_address_" + column + "_not_blank_check");
    }

    // ---------------------------------------------------------------- NOT NULL

    @ParameterizedTest
    @ValueSource(strings = {
            "customer_id", "address_type", "zip_code", "street", "number", "district", "city", "state"})
    void rejectsAddressWithoutRequiredColumn(String column) {
        assertViolation(() -> validAddress().without(column).insert(jdbc),
                DataIntegrityViolationException.class, NOT_NULL_VIOLATION,
                "column \"" + column + "\"");
    }

    @Test
    void acceptsAddressWithoutComplement() {
        UUID id = validAddress().without("complement").insert(jdbc);

        String complement = jdbc.queryForObject(
                "SELECT complement FROM customer_address WHERE id = ?", String.class, id);

        assertThat(complement).isNull();
    }

    // ---------------------------------------------------------------- created_at

    @Test
    void fillsCreatedAtWithNowWhenOmitted() {
        UUID id = validAddress().without("created_at").insert(jdbc);

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT created_at, now() AS tx_now FROM customer_address WHERE id = ?", id);

        // now() é o instante de início da transação; o teste roda numa só transação.
        assertThat(row.get("created_at")).isNotNull().isEqualTo(row.get("tx_now"));
    }

    // ---------------------------------------------------------------- apagar o cliente

    /**
     * Sem {@code ON DELETE CASCADE}: apagar o cliente não pode levar junto os endereços em silêncio.
     */
    @Test
    void rejectsDeletingCustomerThatHasAddress() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);
        validAddress().with("customer_id", customerId).insert(jdbc);

        assertViolation(() -> CustomerRows.deleteCustomer(jdbc, customerId),
                DataIntegrityViolationException.class, FOREIGN_KEY_VIOLATION, "customer_address_customer_id_fkey");
    }

    @Test
    void acceptsDeletingCustomerWithoutAddress() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);

        int deleted = CustomerRows.deleteCustomer(jdbc, customerId);

        assertThat(deleted).isEqualTo(1);
    }

    // ---------------------------------------------------------------- apoio

    /** Tipo padrão BILLING: não esbarra no "um residencial" quando o teste não é sobre isso. */
    private TableRow validAddress() {
        return TableRow.into("customer_address")
                .with("id", UUID.randomUUID())
                .with("customer_id", CustomerRows.insertCustomer(jdbc))
                .with("zip_code", "01310100")
                .with("address_type", "BILLING")
                .with("street", "Avenida Paulista")
                .with("number", "1578")
                .with("complement", "Andar 2")
                .with("district", "Bela Vista")
                .with("city", "Sao Paulo")
                .with("state", "SP")
                .with("country", "BR")
                .with("created_at", OffsetDateTime.now());
    }
}
