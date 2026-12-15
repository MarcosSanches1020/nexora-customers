package dev.nexora.customers;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.jdbc.core.JdbcTemplate;

/** Toda coluna da V1 e da V4 preenchida: "sem a coluna X" só prova algo se a linha de partida tem X. */
final class CustomerRows {

    static final int HMAC_SHA256_BYTES = 32;
    private static final int SAMPLE_CIPHERTEXT_BYTES = 48;
    private static final long SAMPLE_MONTHLY_INCOME_CENTS = 500_000L;

    private CustomerRows() {
    }

    static TableRow validCustomer() {
        return TableRow.into("customer")
                .with("id", UUID.randomUUID())
                .with("document_hash", randomBytes(HMAC_SHA256_BYTES))
                .with("document_encrypted", randomBytes(SAMPLE_CIPHERTEXT_BYTES))
                .with("document_last_five", "78900")
                .with("full_name", "Ana Souza")
                .with("birth_date", LocalDate.of(1990, 5, 17))
                .with("email", "ana+" + UUID.randomUUID() + "@x.com")
                .with("phone", "+5511999990000")
                .with("status", "PENDING_KYC")
                .with("created_at", OffsetDateTime.now())
                .with("updated_at", OffsetDateTime.now())
                .with("monthly_income_cents", SAMPLE_MONTHLY_INCOME_CENTS)
                .with("monthly_income_currency", "BRL");
    }

    static UUID insertCustomer(JdbcTemplate jdbc) {
        return validCustomer().insert(jdbc);
    }

    static int deleteCustomer(JdbcTemplate jdbc, UUID customerId) {
        return jdbc.update("DELETE FROM customer WHERE id = ?", customerId);
    }

    static byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        ThreadLocalRandom.current().nextBytes(bytes);
        return bytes;
    }
}
