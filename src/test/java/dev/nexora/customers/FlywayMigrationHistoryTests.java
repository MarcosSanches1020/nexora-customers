package dev.nexora.customers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class FlywayMigrationHistoryTests {

    /** Banco descartável não acusa migration editada: o checksum fixado aqui acusa. */
    private static final int V1_CHECKSUM = 1266947724;
    private static final int V2_CHECKSUM = 127502282;
    private static final int V3_CHECKSUM = -440364364;
    private static final int V4_CHECKSUM = -1311250517;

    @Autowired
    private JdbcTemplate jdbc;

    @ParameterizedTest
    @ValueSource(strings = {"1", "2", "3", "4"})
    void appliesMigrationSuccessfully(String version) {
        assertThat(historyOf(version)).singleElement()
                .satisfies(row -> assertThat(row.get("success")).isEqualTo(true));
    }

    @Test
    void appliesV4AfterV3() {
        assertThat(installedRankOf("4")).isGreaterThan(installedRankOf("3"));
    }

    @Test
    void appliedV1IsNotRewritten() {
        assertThat(checksumOf("1")).isEqualTo(V1_CHECKSUM);
    }

    @Test
    void appliedV2IsNotRewritten() {
        assertThat(checksumOf("2")).isEqualTo(V2_CHECKSUM);
    }

    @Test
    void appliedV3IsNotRewritten() {
        assertThat(checksumOf("3")).isEqualTo(V3_CHECKSUM);
    }

    @Test
    void appliedV4IsNotRewritten() {
        assertThat(checksumOf("4")).isEqualTo(V4_CHECKSUM);
    }

    private List<Map<String, Object>> historyOf(String version) {
        return jdbc.queryForList(
                "SELECT version, success FROM flyway_schema_history WHERE version = ?", version);
    }

    private int installedRankOf(String version) {
        return jdbc.queryForObject(
                "SELECT installed_rank FROM flyway_schema_history WHERE version = ?", Integer.class, version);
    }

    private int checksumOf(String version) {
        return jdbc.queryForObject(
                "SELECT checksum FROM flyway_schema_history WHERE version = ?", Integer.class, version);
    }
}
