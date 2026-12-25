package sn.wotei.video.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import sn.wotei.video.support.TestContainers;

/** Démarre le vrai profil prod, avec les seules variables d'environnement obligatoires. */
@Testcontainers
@SpringBootTest(properties = "app.logging.dir=target/logs-prod")
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ProdProfileTest {

    private static final String REDIS_PASSWORD = "mot-de-passe-de-test";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(TestContainers.POSTGRES_IMAGE);

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(TestContainers.REDIS_IMAGE)
            .withCommand("redis-server", "--requirepass", REDIS_PASSWORD)
            .withExposedPorts(TestContainers.REDIS_PORT);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LockProvider lockProvider;

    @DynamicPropertySource
    static void environment(DynamicPropertyRegistry registry) {
        registry.add("DB_URL", POSTGRES::getJdbcUrl);
        registry.add("DB_USERNAME", POSTGRES::getUsername);
        registry.add("DB_PASSWORD", POSTGRES::getPassword);
        registry.add("REDIS_HOST", REDIS::getHost);
        registry.add("REDIS_PORT", REDIS::getFirstMappedPort);
        registry.add("REDIS_PASSWORD", () -> REDIS_PASSWORD);
        registry.add("CLOUDFLARE_TURN_KEY_ID", () -> "cle-de-test");
        registry.add("CLOUDFLARE_TURN_KEY_SECRET", () -> "secret-de-test");
        registry.add("CORS_ALLOWED_ORIGINS", () -> "https://wotei.example");
    }

    @Test
    void should_be_ready_when_only_required_variables_are_set() throws Exception {
        mockMvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/v3/api-docs", "/swagger-ui/index.html", "/actuator/env"})
    void should_hide_documentation_and_internals(String path) throws Exception {
        mockMvc.perform(get(path).with(user("visiteur"))).andExpect(status().isForbidden());
    }

    @Test
    void should_give_a_scheduled_lock_to_a_single_holder() {
        LockConfiguration configuration = new LockConfiguration(
                Instant.now(), "test", Duration.ofMinutes(1), Duration.ZERO);

        assertThat(lockProvider.lock(configuration)).isPresent();
        assertThat(lockProvider.lock(configuration)).isEmpty();
    }
}
