package sn.jokko.shared.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import sn.jokko.shared.domain.port.out.LocalisationPort;
import sn.jokko.support.TestContainers;

@Testcontainers
class SchemaMigrationTest {

    private static final String INSERT_KEY = """
            INSERT INTO idempotency_key (user_id, idempotency_key, request_hash, status, expires_at)
            VALUES (?, 'cle', repeat('a', 64), 'IN_PROGRESS', now() + interval '1 day')""";
    private static final String INSERT_EVENT = "INSERT INTO processed_event (consumer, event_id) VALUES (?, ?)";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(TestContainers.POSTGRES_IMAGE);

    private static Flyway flyway;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrateEmptyDatabase() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbc = new JdbcTemplate(dataSource);
        flyway = Flyway.configure()
                .dataSource(dataSource)
                .placeholders(Map.of("app_role", POSTGRES.getUsername()))
                .load();
        flyway.migrate();
    }

    @Test
    void should_apply_every_migration_on_empty_database() {
        flyway.validate();

        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().applied()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void should_open_every_country() {
        List<String> ouverts = jdbc.queryForList("SELECT code FROM politique_pays WHERE actif", String.class);

        assertThat(ouverts).contains(Locale.getISOCountries()).contains("XK", LocalisationPort.INCONNU);
    }

    @Test
    void should_refuse_same_idempotency_key_for_same_user() {
        UUID user = UUID.randomUUID();
        jdbc.update(INSERT_KEY, user);

        assertThatThrownBy(() -> jdbc.update(INSERT_KEY, user)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void should_process_event_once_per_consumer() {
        UUID event = UUID.randomUUID();
        jdbc.update(INSERT_EVENT, "a", event);
        jdbc.update(INSERT_EVENT, "b", event);

        assertThatThrownBy(() -> jdbc.update(INSERT_EVENT, "a", event)).isInstanceOf(DuplicateKeyException.class);
    }
}
