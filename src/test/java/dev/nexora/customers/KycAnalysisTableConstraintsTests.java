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
 * Restrições da tabela {@code kyc_analysis} (V2), exercitadas com INSERT de verdade no
 * Postgres. Cada caso que deve falhar tem um irmão que deve passar: prova que a falha vem
 * da regra, não do INSERT. Cada teste roda numa transação que sofre rollback no fim.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class KycAnalysisTableConstraintsTests {

    @Autowired
    private JdbcTemplate jdbc;

    // ---------------------------------------------------------------- result (CHECK)

    @ParameterizedTest
    @ValueSource(strings = {"APPROVED", "REJECTED"})
    void acceptsEveryKycResult(String result) {
        assertThatCode(() -> validAnalysis().with("result", result).insert(jdbc))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"MAYBE", "approved", ""})
    void rejectsResultOutsideTheList(String result) {
        assertViolation(() -> validAnalysis().with("result", result).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION, "kyc_analysis_result_check");
    }

    // ---------------------------------------------------------------- customer_id (FK)

    @Test
    void acceptsAnalysisOfExistingCustomer() {
        assertThatCode(() -> validAnalysis().insert(jdbc)).doesNotThrowAnyException();
    }

    @Test
    void rejectsAnalysisOfUnknownCustomer() {
        assertViolation(() -> validAnalysis().with("customer_id", UUID.randomUUID()).insert(jdbc),
                DataIntegrityViolationException.class, FOREIGN_KEY_VIOLATION,
                "kyc_analysis_customer_id_fkey");
    }

    // ---------------------------------------------------------------- reason (não vazio)

    /** Decisão auditável: o motivo precisa dizer alguma coisa. */
    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", " \n "})
    void rejectsBlankReason(String reason) {
        assertViolation(() -> validAnalysis().with("reason", reason).insert(jdbc),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "kyc_analysis_reason_not_blank_check");
    }

    // ---------------------------------------------------------------- rules_applied (JSONB)

    @Test
    void rejectsRulesAppliedThatIsNotJson() {
        assertViolation(() -> validAnalysis().with("rules_applied", typedByColumn("cpf valido")).insert(jdbc),
                DataIntegrityViolationException.class, INVALID_TEXT_REPRESENTATION, "type json");
    }

    // ---------------------------------------------------------------- NOT NULL

    @ParameterizedTest
    @ValueSource(strings = {"customer_id", "result", "reason", "rules_applied"})
    void rejectsAnalysisWithoutRequiredColumn(String column) {
        assertViolation(() -> validAnalysis().without(column).insert(jdbc),
                DataIntegrityViolationException.class, NOT_NULL_VIOLATION,
                "column \"" + column + "\"");
    }

    // ---------------------------------------------------------------- analyzed_at

    @Test
    void fillsAnalyzedAtWithNowWhenOmitted() {
        UUID id = validAnalysis().without("analyzed_at").insert(jdbc);

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT analyzed_at, now() AS tx_now FROM kyc_analysis WHERE id = ?", id);

        // now() é o instante de início da transação; o teste roda numa só transação.
        assertThat(row.get("analyzed_at")).isNotNull().isEqualTo(row.get("tx_now"));
    }

    // ---------------------------------------------------------------- append-only

    /** A análise já gravada é o "por quê" da decisão: reescrever apaga a explicação. */
    @Test
    void rejectsUpdateOfRecordedAnalysis() {
        UUID id = validAnalysis().insert(jdbc);

        assertViolation(() -> jdbc.update("UPDATE kyc_analysis SET result = 'REJECTED' WHERE id = ?", id),
                DataIntegrityViolationException.class, RESTRICT_VIOLATION, "kyc_analysis is append-only");
    }

    @Test
    void rejectsDeleteOfRecordedAnalysis() {
        UUID id = validAnalysis().insert(jdbc);

        assertViolation(() -> jdbc.update("DELETE FROM kyc_analysis WHERE id = ?", id),
                DataIntegrityViolationException.class, RESTRICT_VIOLATION, "kyc_analysis is append-only");
    }

    /** Irmão dos dois acima: o trigger barra mudança, não o registro de uma nova análise. */
    @Test
    void acceptsNewAnalysisForCustomerAlreadyAnalyzed() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);
        validAnalysis().with("customer_id", customerId).with("result", "REJECTED").insert(jdbc);

        assertThatCode(() -> validAnalysis().with("customer_id", customerId).insert(jdbc))
                .doesNotThrowAnyException();
    }

    // ---------------------------------------------------------------- apagar o cliente

    /**
     * Sem {@code ON DELETE CASCADE}: apagar o cliente não pode levar junto o motivo do KYC.
     */
    @Test
    void rejectsDeletingCustomerThatHasAnalysis() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);
        validAnalysis().with("customer_id", customerId).insert(jdbc);

        assertViolation(() -> CustomerRows.deleteCustomer(jdbc, customerId),
                DataIntegrityViolationException.class, FOREIGN_KEY_VIOLATION, "kyc_analysis_customer_id_fkey");
    }

    @Test
    void acceptsDeletingCustomerWithoutAnalysis() {
        UUID customerId = CustomerRows.insertCustomer(jdbc);

        int deleted = CustomerRows.deleteCustomer(jdbc, customerId);

        assertThat(deleted).isEqualTo(1);
    }

    // ---------------------------------------------------------------- apoio

    private TableRow validAnalysis() {
        return TableRow.into("kyc_analysis")
                .with("id", UUID.randomUUID())
                .with("customer_id", CustomerRows.insertCustomer(jdbc))
                .with("result", "APPROVED")
                .with("reason", "CPF valido e maior de 18 anos")
                .with("rules_applied", typedByColumn("{\"ruleVersion\": 1, \"rules\": [\"CPF_VALID\", \"ADULT\"]}"))
                .with("analyzed_at", OffsetDateTime.now());
    }
}
