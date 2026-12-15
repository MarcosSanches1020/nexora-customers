package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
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
 * Restrições da tabela {@code customer} (V1), exercitadas com INSERT de verdade no Postgres.
 *
 * <p>Toda falha é conferida pelo <b>tipo</b>: SQLState do Postgres e nome da constraint ou
 * coluna. "Deu erro" não basta - um INSERT pode falhar por outro motivo (coluna digitada
 * errado, tipo incompatível) e o teste passaria verde pelo motivo errado. E cada caso que
 * deve falhar tem um irmão que deve passar: prova que a falha vem da regra, não do INSERT.
 *
 * <p>{@code document_hash}/{@code document_encrypted} recebem bytes arbitrários; o HMAC e o
 * AES-GCM são outro card. Cada teste roda numa transação que sofre rollback no fim.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class CustomerTableConstraintsTests {

    private static final String NOT_NULL_VIOLATION = "23502";
    private static final String UNIQUE_VIOLATION = "23505";
    private static final String CHECK_VIOLATION = "23514";
    private static final String STRING_TOO_LONG = "22001";

    @Autowired
    private JdbcTemplate jdbc;

    // ---------------------------------------------------------------- status (CHECK)

    @ParameterizedTest
    @ValueSource(strings = {"PENDING_KYC", "APPROVED", "REJECTED", "SUSPENDED", "CLOSED"})
    void acceptsEveryLifecycleStatus(String status) {
        assertThatCode(() -> insert(validCustomer().with("status", status))).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"FOO", "pending_kyc", ""})
    void rejectsStatusOutsideTheLifecycle(String status) {
        assertViolation(() -> insert(validCustomer().with("status", status)),
                DataIntegrityViolationException.class, CHECK_VIOLATION, "customer_status_check");
    }

    // ---------------------------------------------------------------- document_last_five

    @Test
    void storesAndReturnsTheFiveLastDigits() {
        UUID id = insert(validCustomer().with("document_last_five", "78900"));

        String lastFive = jdbc.queryForObject(
                "SELECT document_last_five FROM customer WHERE id = ?", String.class, id);

        assertThat(lastFive).isEqualTo("78900");
    }

    @ParameterizedTest
    @ValueSource(strings = {"78900", "00000"})
    void acceptsFiveDigitsInLastFive(String lastFive) {
        assertThatCode(() -> insert(validCustomer().with("document_last_five", lastFive)))
                .doesNotThrowAnyException();
    }

    /**
     * CHAR(5) só limita o tamanho: sem CHECK, letras passariam e {@code '789'} viraria
     * {@code '789  '} (completado com espaços). A máscara {@code ***.***.789-00} exige
     * exatamente cinco dígitos.
     */
    @ParameterizedTest
    @ValueSource(strings = {"ab   ", "789"})
    void rejectsLastFiveThatIsNotFiveDigits(String lastFive) {
        assertViolation(() -> insert(validCustomer().with("document_last_five", lastFive)),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_document_last_five_check");
    }

    @Test
    void rejectsMoreThanFiveCharactersInLastFive() {
        assertViolation(() -> insert(validCustomer().with("document_last_five", "789001")),
                DataIntegrityViolationException.class, STRING_TOO_LONG, "character(5)");
    }

    // ---------------------------------------------------------------- document_hash (UNIQUE)

    @Test
    void rejectsSecondCustomerWithSameDocumentHash() {
        byte[] hash = randomBytes();
        insert(validCustomer().with("document_hash", hash));

        assertViolation(() -> insert(validCustomer().with("document_hash", hash)),
                DuplicateKeyException.class, UNIQUE_VIOLATION, "customer_document_hash_key");
    }

    @Test
    void acceptsSecondCustomerWithDifferentDocumentHash() {
        insert(validCustomer());

        assertThatCode(() -> insert(validCustomer())).doesNotThrowAnyException();
    }

    // ---------------------------------------------------------------- document_hash (tamanho)

    /** HMAC-SHA256 tem sempre 32 bytes; qualquer outro tamanho é dado corrompido. */
    @Test
    void acceptsDocumentHashWithThirtyTwoBytes() {
        assertThatCode(() -> insert(validCustomer().with("document_hash", randomBytes(32))))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 31, 33, 64})
    void rejectsDocumentHashWithOtherLength(int length) {
        assertViolation(() -> insert(validCustomer().with("document_hash", randomBytes(length))),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_document_hash_length_check");
    }

    // ---------------------------------------------------------------- full_name (não vazio)

    @ParameterizedTest
    @ValueSource(strings = {"Ana", " Ana Souza ", "\tAna\n"})
    void acceptsFullNameWithContent(String fullName) {
        assertThatCode(() -> insert(validCustomer().with("full_name", fullName)))
                .doesNotThrowAnyException();
    }

    /** Nome não é normalizado, mas precisa ter ao menos um caractere que não seja whitespace. */
    @ParameterizedTest
    @ValueSource(strings = {"", " ", "     ", "\t", "\n", "\r\n", " \t\n "})
    void rejectsBlankFullName(String fullName) {
        assertViolation(() -> insert(validCustomer().with("full_name", fullName)),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_full_name_not_blank_check");
    }

    // ---------------------------------------------------------------- email
    //
    // Duas travas com papéis diferentes:
    //  - customer_email_normalized_check: o banco só aceita email já normalizado
    //    (minúsculo, sem nenhum whitespace). Quem normaliza é a aplicação.
    //  - customer_email_lower_key: unicidade sem diferenciar maiúsculas. Com o CHECK de
    //    pé, todo email gravado já é minúsculo e ela cobre a duplicata exata. Que ela é
    //    índice sobre lower(email), e não UNIQUE simples, é provado em
    //    CustomerTableSchemaTests (emailHasUniqueIndexOnLowerEmail e
    //    emailHasNoPlainUniqueConstraintOrIndex).

    @ParameterizedTest
    @ValueSource(strings = {
            "Ana@x.com", "ANA@X.COM",
            " ana@x.com", "ana@x.com ", " ana@x.com ",
            "\tana@x.com", "ana@x.com\t", "\nana@x.com", "ana@x.com\n", "ana@x.com\r\n",
            "ana @x.com", "ana\t@x.com", "ana\n@x.com"})
    void rejectsEmailThatIsNotNormalized(String email) {
        assertViolation(() -> insert(validCustomer().with("email", email)),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_email_normalized_check");
    }

    @Test
    void acceptsNormalizedEmail() {
        assertThatCode(() -> insert(validCustomer().with("email", "ana@x.com")))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsSecondCustomerWithSameEmail() {
        insert(validCustomer().with("email", "ana@x.com"));

        assertViolation(() -> insert(validCustomer().with("email", "ana@x.com")),
                DuplicateKeyException.class, UNIQUE_VIOLATION, "customer_email_lower_key");
    }

    /**
     * {@code Ana@x.com} depois de {@code ana@x.com}, com as duas travas de pé: o CHECK
     * barra primeiro, antes de o índice ser consultado.
     */
    @Test
    void rejectsSecondCustomerWithSameEmailInDifferentCase() {
        insert(validCustomer().with("email", "ana@x.com"));

        assertViolation(() -> insert(validCustomer().with("email", "Ana@x.com")),
                DataIntegrityViolationException.class, CHECK_VIOLATION,
                "customer_email_normalized_check");
    }

    @Test
    void acceptsSecondCustomerWithDifferentEmail() {
        insert(validCustomer().with("email", "ana@x.com"));

        assertThatCode(() -> insert(validCustomer().with("email", "bia@x.com")))
                .doesNotThrowAnyException();
    }

    // ---------------------------------------------------------------- NOT NULL

    @ParameterizedTest
    @ValueSource(strings = {
            "email", "full_name", "birth_date", "document_last_five",
            "document_hash", "document_encrypted", "status"})
    void rejectsCustomerWithoutRequiredColumn(String column) {
        assertViolation(() -> insert(validCustomer().without(column)),
                DataIntegrityViolationException.class, NOT_NULL_VIOLATION,
                "column \"" + column + "\"");
    }

    @Test
    void acceptsCustomerWithoutPhone() {
        UUID id = insert(validCustomer().without("phone"));

        String phone = jdbc.queryForObject("SELECT phone FROM customer WHERE id = ?", String.class, id);

        assertThat(phone).isNull();
    }

    // ---------------------------------------------------------------- timestamps

    @Test
    void fillsCreatedAtAndUpdatedAtWithNowWhenOmitted() {
        UUID id = insert(validCustomer().without("created_at").without("updated_at"));

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT created_at, updated_at, now() AS tx_now FROM customer WHERE id = ?", id);

        // now() é o instante de início da transação; o teste roda numa só transação,
        // então o default tem que ser exatamente esse valor.
        assertThat(row.get("created_at")).isNotNull().isEqualTo(row.get("tx_now"));
        assertThat(row.get("updated_at")).isNotNull().isEqualTo(row.get("tx_now"));
    }

    // ---------------------------------------------------------------- apoio

    private static NewCustomer validCustomer() {
        return new NewCustomer()
                .with("id", UUID.randomUUID())
                .with("document_hash", randomBytes())
                .with("document_encrypted", randomBytes())
                .with("document_last_five", "78900")
                .with("full_name", "Ana Souza")
                .with("birth_date", LocalDate.of(1990, 5, 17))
                .with("email", "ana+" + UUID.randomUUID() + "@x.com")
                .with("phone", "+5511999990000")
                .with("status", "PENDING_KYC")
                .with("created_at", OffsetDateTime.now())
                .with("updated_at", OffsetDateTime.now());
    }

    private UUID insert(NewCustomer customer) {
        Map<String, Object> values = customer.values;
        String columns = String.join(", ", values.keySet());
        String placeholders = values.keySet().stream().map(c -> "?").collect(Collectors.joining(", "));
        jdbc.update("INSERT INTO customer (" + columns + ") VALUES (" + placeholders + ")",
                values.values().toArray());
        return (UUID) values.get("id");
    }

    /**
     * Confere a exceção do Spring, o SQLState e o trecho da mensagem do Postgres que
     * identifica a regra violada (nome da constraint ou da coluna). A mensagem lida é a
     * do {@link SQLException} de origem, não a do Spring, que também carrega o SQL.
     */
    private static void assertViolation(ThrowingCallable insert,
            Class<? extends DataIntegrityViolationException> springType,
            String sqlState, String identifies) {
        assertThatThrownBy(insert)
                .isInstanceOf(springType)
                .satisfies(e -> {
                    SQLException cause = sqlExceptionIn(e);
                    assertThat(cause.getSQLState()).isEqualTo(sqlState);
                    assertThat(cause.getMessage()).contains(identifies);
                });
    }

    private static SQLException sqlExceptionIn(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql) {
                return sql;
            }
        }
        throw new AssertionError("nenhuma SQLException na cadeia de " + error, error);
    }

    /** 32 bytes: o tamanho de um HMAC-SHA256, exigido em {@code document_hash}. */
    private static byte[] randomBytes() {
        return randomBytes(32);
    }

    private static byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        ThreadLocalRandom.current().nextBytes(bytes);
        return bytes;
    }

    /** Linha a inserir; remover a coluna do mapa é o "INSERT sem a coluna" do DoD. */
    private static final class NewCustomer {
        private final Map<String, Object> values = new LinkedHashMap<>();

        NewCustomer with(String column, Object value) {
            values.put(column, value);
            return this;
        }

        NewCustomer without(String column) {
            values.remove(column);
            return this;
        }
    }
}
