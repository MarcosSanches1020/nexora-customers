package dev.nexora.customers;

import static dev.nexora.customers.ConstraintViolationAssertions.assertViolation;
import static dev.nexora.customers.PostgresSqlState.CHECK_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.INVALID_TEXT_REPRESENTATION;
import static dev.nexora.customers.PostgresSqlState.NOT_NULL_VIOLATION;
import static dev.nexora.customers.PostgresSqlState.UNIQUE_VIOLATION;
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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class OutboxTableConstraintsTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void storesNewEventAsPendingWhenPublishedAtIsOmitted() {
        UUID id = validEvent().insert(jdbc);

        OffsetDateTime publishedAt = jdbc.queryForObject(
                "SELECT published_at FROM outbox WHERE id = ?", OffsetDateTime.class, id);

        assertThat(publishedAt).isNull();
    }

    @Test
    void fillsCreatedAtWithNowWhenOmitted() {
        UUID id = validEvent().without("created_at").insert(jdbc);

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT created_at, now() AS tx_now FROM outbox WHERE id = ?", id);

        // now() é o instante de início da transação; o teste roda numa só transação.
        assertThat(row.get("created_at")).isNotNull().isEqualTo(row.get("tx_now"));
    }

    @Test
    void acceptsMarkingPendingEventAsPublished() {
        UUID id = validEvent().insert(jdbc);

        int marked = jdbc.update(
                "UPDATE outbox SET published_at = now() WHERE id = ? AND published_at IS NULL", id);

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT published_at, now() AS tx_now FROM outbox WHERE id = ?", id);
        assertThat(marked).isEqualTo(1);
        assertThat(row.get("published_at")).isNotNull().isEqualTo(row.get("tx_now"));
    }

    @Test
    void readsPayloadFieldByJsonKey() {
        UUID id = validEvent()
                .with("payload", typedByColumn("{\"status\": \"APPROVED\"}"))
                .insert(jdbc);

        String status = jdbc.queryForObject(
                "SELECT payload->>'status' FROM outbox WHERE id = ?", String.class, id);

        assertThat(status).isEqualTo("APPROVED");
    }

    @Test
    void rejectsPayloadThatIsNotJson() {
        assertViolation(() -> validEvent().with("payload", typedByColumn("customer approved")).insert(jdbc),
                DataIntegrityViolationException.class, INVALID_TEXT_REPRESENTATION, "type json");
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[]", "\"CustomerApproved\"", "42", "true"})
    void rejectsPayloadThatIsNotJsonObject(String payload) {
        assertViolation(() -> validEvent().with("payload", typedByColumn(payload)).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION, "outbox_payload_object_check");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", " \n "})
    void rejectsBlankAggregateType(String aggregateType) {
        assertViolation(() -> validEvent().with("aggregate_type", aggregateType).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "outbox_aggregate_type_not_blank_check");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", " \n "})
    void rejectsBlankEventType(String eventType) {
        assertViolation(() -> validEvent().with("event_type", eventType).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "outbox_event_type_not_blank_check");
    }

    @ParameterizedTest
    @ValueSource(strings = {"id", "aggregate_type", "aggregate_id", "event_type", "payload"})
    void rejectsEventWithoutRequiredColumn(String column) {
        assertViolation(() -> validEvent().without(column).insert(jdbc),
                DataIntegrityViolationException.class, NOT_NULL_VIOLATION,
                "column \"" + column + "\"");
    }

    @Test
    void rejectsSecondEventWithSameId() {
        UUID id = validEvent().insert(jdbc);

        assertViolation(() -> validEvent().with("id", id).insert(jdbc),
                DuplicateKeyException.class, UNIQUE_VIOLATION, "outbox_pkey");
    }

    @Test
    void acceptsManyEventsForTheSameAggregate() {
        UUID customerId = UUID.randomUUID();
        validEvent().with("aggregate_id", customerId).with("event_type", "CustomerRegistered").insert(jdbc);

        assertThatCode(() -> validEvent().with("aggregate_id", customerId).insert(jdbc))
                .doesNotThrowAnyException();
    }

    private TableRow validEvent() {
        return TableRow.into("outbox")
                .with("id", UUID.randomUUID())
                .with("aggregate_type", "Customer")
                .with("aggregate_id", UUID.randomUUID())
                .with("event_type", "CustomerApproved")
                .with("payload", typedByColumn("{\"customerId\": \"" + UUID.randomUUID() + "\"}"))
                .with("created_at", OffsetDateTime.now());
    }
}
