package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Cada migration versionada foi aplicada com sucesso: "{@code flyway migrate} aplica a Vn
 * sem erro", item de DoD de todo card de migration.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class FlywayMigrationHistoryTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void appliesV1Successfully() {
        assertThat(historyOf("1")).singleElement()
                .satisfies(row -> assertThat(row.get("success")).isEqualTo(true));
    }

    @Test
    void appliesV2Successfully() {
        assertThat(historyOf("2")).singleElement()
                .satisfies(row -> assertThat(row.get("success")).isEqualTo(true));
    }

    private List<Map<String, Object>> historyOf(String version) {
        return jdbc.queryForList(
                "SELECT version, success FROM flyway_schema_history WHERE version = ?", version);
    }
}
