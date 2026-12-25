package sn.wotei.video.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** PostgreSQL et Redis réels, aux versions de production. */
@TestConfiguration(proxyBeanMethods = false)
public class TestContainers {

    public static final String POSTGRES_IMAGE = "postgres:19-alpine";
    public static final String REDIS_IMAGE = "redis:8-alpine";
    public static final int REDIS_PORT = 6379;

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(POSTGRES_IMAGE).withUsername("wotei");
    }

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
        return new GenericContainer<>(REDIS_IMAGE).withExposedPorts(REDIS_PORT);
    }
}
