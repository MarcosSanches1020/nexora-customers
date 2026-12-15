package dev.nexora.customers;

import static dev.nexora.customers.ConstraintViolationAssertions.assertViolation;
import static dev.nexora.customers.PostgresSqlState.CHECK_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.FOREIGN_KEY_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.INVALID_TEXT_REPRESENTATION;
import static dev.nexora.customers.PostgresSqlState.NOT_NULL_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.RESTRICT_VIOLATION;
import static dev.nexora.customers.PostgresValues.typedByColumn;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * Restrições da tabela {@code customer_contact_history} (V2), exercitadas com INSERT de
 * verdade no Postgres. Trilha de auditoria de troca de email/telefone: sem autor, sem IP
 * ou sem valor novo ela não serve para investigar fraude. Cada caso que deve falhar tem
 * um irmão que deve passar. Cada teste roda numa transação que sofre rollback no fim.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class CustomerContactHistoryTableConstraintsTests {

    @Autowired
    private JdbcTemplate jdbc;

    // ---------------------------------------------------------------- field (CHECK)

    @ParameterizedTest
    @ValueSource(strings = {"EMAIL", "PHONE"})
    void acceptsEveryContactField(String field) {
        assertThatCode(() -> validChange().with("field", field).insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADDRESS", "email", ""})
    void rejectsFieldOutsideTheList(String field) {
        assertViolation(() -> validChange().with("field", field).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_contact_history_field_check");
    }

    // ---------------------------------------------------------------- old_value

    /** Primeiro registro do campo: não havia valor anterior. */
    @Test
    void acceptsChangeWithoutOldValue() {
        UUID id = validChange().without("old_value").insert(jdbc);

        String oldValue = jdbc.queryForObject(
                "SELECT old_value FROM customer_contact_history WHERE id = ?", String.class, id);

        assertThat(oldValue).isNull();
    }

    // ---------------------------------------------------------------- customer_id (FK)

    @Test
    void acceptsChangeOfExistingCustomer() {
        assertThatCode(() -> validChange().insert(jdbc)).doesNotThrowAnyException();
    }

    @Test
    void rejectsChangeOfUnknownCustomer() {
        assertViolation(() -> validChange().with("customer_id", UUID.randomUUID()).insert(jdbc),
                DataIntegrityViolationException.class, FOREIGN_KEY_VIOLATION,
                "customer_contact_history_customer_id_fkey");
    }

    // ---------------------------------------------------------------- source_ip (INET)

    @ParameterizedTest
    @ValueSource(strings = {"203.0.113.10", "2001:db8::1"})
    void acceptsValidSourceIp(String address) {
        assertThatCode(() -> validChange().with("source_ip", typedByColumn(address)).insert(jdbc))
                .doesNotThrowAnyException();
    }

    /** A coluna é INET, não TEXT: o próprio tipo recusa o que não é endereço IP. */
    @ParameterizedTest
    @ValueSource(strings = {"999.1.1.1", "not-an-ip", ""})
    void rejectsInvalidSourceIp(String address) {
        assertViolation(() -> validChange().with("source_ip", typedByColumn(address)).insert(jdbc),
                DataIntegrityViolationException.class, INVALID_TEXT_REPRESENTATION, "type inet");
    }

    // ---------------------------------------------------------------- NOT NULL

    @ParameterizedTest
    @ValueSource(strings = {"customer_id", "field", "new_value", "changed_by", "source_ip"})
    void rejectsChangeWithoutRequiredColumn(String column) {
        assertViolation(() -> validChange().without(column).insert(jdbc),
                DataIntegrityViolationException.class, NOT_NULL_VIOLATION,
                "column \"" + column + "\"");
    }

    // ---------------------------------------------------------------- changed_at

    @Test
    void fillsChangedAtWithNowWhenOmitted() {
        UUID id = validChange().without("changed_at").insert(jdbc);

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT changed_at, now() AS tx_now FROM customer_contact_history WHERE id = ?", id);

        // now() é o instante de início da transação; o teste roda numa só transação.
        assertThat(row.get("changed_at")).isNotNull().isEqualTo(row.get("tx_now"));
    }

    // ---------------------------------------------------------------- append-only

    /** Trilha de auditoria que alguém pode editar não é trilha. */
    @Test
    void rejectsUpdateOfRecordedChange() {
        UUID id = validChange().insert(jdbc);

        assertViolation(() -> jdbc.update(
                        "UPDATE customer_contact_history SET new_value = 'fraude@x.com' WHERE id = ?", id),
                DataIntegrityViolationException.class, RESTRICT_VIOLATION,
                "customer_contact_history is append-only");
    }

    @Test
    void rejectsDeleteOfRecordedChange() {
        UUID id = validChange().insert(jdbc);

        assertViolation(() -> jdbc.update("DELETE FROM customer_contact_history WHERE id = ?", id),
                DataIntegrityViolationException.class, RESTRICT_VIOLATION,
                "customer_contact_history is append-only");
    }

    /** Irmão dos dois acima: o trigger barra mudança, não o registro de uma nova troca. */
    @Test
    void acceptsNewChangeForFieldAlreadyChanged() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);
        validChange().with("customer_id", customerId).insert(jdbc);

        assertThatCode(() -> validChange().with("customer_id", customerId)
                        .with("old_value", "ana.souza@x.com").with("new_value", "ana.s@x.com").insert(jdbc))
                .doesNotThrowAnyException();
    }

    // ---------------------------------------------------------------- apagar o cliente

    /**
     * Sem {@code ON DELETE CASCADE}: apagar o cliente não pode levar junto a trilha de troca de contato.
     */
    @Test
    void rejectsDeletingCustomerThatHasContactHistory() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);
        validChange().with("customer_id", customerId).insert(jdbc);

        assertViolation(() -> CustomerRows.deleteCustomer(jdbc, customerId),
                DataIntegrityViolationException.class, FOREIGN_KEY_VIOLATION, "customer_contact_history_customer_id_fkey");
    }

    @Test
    void acceptsDeletingCustomerWithoutContactHistory() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);

        int deleted = CustomerRows.deleteCustomer(jdbc, customerId);

        assertThat(deleted).isEqualTo(1);
    }

    // ---------------------------------------------------------------- apoio

    private TableRow validChange() {
        return TableRow.into("customer_contact_history")
                .with("id", UUID.randomUUID())
                .with("customer_id", CustomerRows.insertCustomer(jdbc))
                .with("field", "EMAIL")
                .with("old_value", "ana@x.com")
                .with("new_value", "ana.souza@x.com")
                .with("changed_at", OffsetDateTime.now())
                .with("changed_by", UUID.randomUUID())
                .with("source_ip", typedByColumn("203.0.113.10"));
    }
}
