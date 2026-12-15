package dev.nexora.customers;

import static dev.nexora.customers.ConstraintViolationAssertions.assertViolation;
import static dev.nexora.customers.PostgresSqlState.UNIQUE_VIOLATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * Vínculo {@code customer.keycloak_subject}, acrescentado pela V2 (DECISOES.md, "V1 saiu sem
 * keycloak_subject — corrigido na V2" e "Autenticacao: Keycloak"). Tipo e nulidade da coluna
 * estão em {@link CustomerTableSchemaTests}; aqui fica a unicidade.
 *
 * <p>Nullable de propósito: o cadastro nasce antes do usuário no Keycloak, que só é criado
 * depois do KYC aprovado. Vários clientes sem vínculo convivem; dois com o mesmo não.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class CustomerKeycloakSubjectTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void keycloakSubjectHasPlainUnique() {
        assertThat(new SchemaCatalog(jdbc).plainUniqueIndexesOn("customer", "keycloak_subject")).isEqualTo(1);
    }

    @Test
    void rejectsSecondCustomerWithSameKeycloakSubject() {
        UUID subject = UUID.randomUUID();
        CustomerRows.validCustomer().with("keycloak_subject", subject).insert(jdbc);

        assertViolation(() -> CustomerRows.validCustomer().with("keycloak_subject", subject).insert(jdbc),
                DuplicateKeyException.class, UNIQUE_VIOLATION, "customer_keycloak_subject_key");
    }

    @Test
    void acceptsSecondCustomerWithDifferentKeycloakSubject() {
        CustomerRows.validCustomer().with("keycloak_subject", UUID.randomUUID()).insert(jdbc);

        assertThatCode(() -> CustomerRows.validCustomer().with("keycloak_subject", UUID.randomUUID()).insert(jdbc))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsManyCustomersNotYetLinkedToKeycloak() {
        CustomerRows.validCustomer().without("keycloak_subject").insert(jdbc);

        assertThatCode(() -> CustomerRows.validCustomer().without("keycloak_subject").insert(jdbc))
                .doesNotThrowAnyException();
    }
}
