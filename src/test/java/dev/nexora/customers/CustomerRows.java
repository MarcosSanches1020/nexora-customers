package dev.nexora.customers;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Cliente válido, com todas as colunas da V1 preenchidas: um teste "sem a coluna X" só
 * prova algo se a linha de partida tem X. {@code keycloak_subject} (V2) fica de fora de
 * propósito: o cliente nasce sem vínculo, que só existe depois do KYC aprovado; quem
 * precisa dele passa com {@code with("keycloak_subject", ...)}. Os bytes do documento são
 * arbitrários: HMAC e AES-GCM são outro card. Cada chamada gera hash e email novos, então dá para inserir quantos
 * clientes o teste precisar sem esbarrar nos UNIQUE.
 */
final class CustomerRows {

    /** Tamanho de um HMAC-SHA256, exigido por {@code customer_document_hash_length_check}. */
    static final int HMAC_SHA256_BYTES = 32;
    /** O cifrado não tem tamanho fixo no schema; qualquer quantidade serve aqui. */
    private static final int SAMPLE_CIPHERTEXT_BYTES = 48;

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
                .with("updated_at", OffsetDateTime.now());
    }

    static UUID insertCustomer(JdbcTemplate jdbc) {
        return validCustomer().insert(jdbc);
    }

    /** Devolve quantas linhas foram apagadas, para o teste provar que o DELETE aconteceu. */
    static int deleteCustomer(JdbcTemplate jdbc, UUID customerId) {
        return jdbc.update("DELETE FROM customer WHERE id = ?", customerId);
    }

    static byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        ThreadLocalRandom.current().nextBytes(bytes);
        return bytes;
    }
}
