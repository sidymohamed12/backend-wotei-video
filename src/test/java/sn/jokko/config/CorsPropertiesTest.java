package sn.jokko.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;

class CorsPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(Properties.class)
            .withPropertyValues(
                    "app.cors.allowed-methods=GET", "app.cors.allowed-headers=Accept", "app.cors.max-age-seconds=60");

    @ParameterizedTest
    @ValueSource(strings = {"*", "https://*.jokko.example", "jokko.example", "https://jokko.example/", ""})
    void should_refuse_to_start_when_origin_is_not_exact(String origin) {
        runner.withPropertyValues("app.cors.allowed-origins=" + origin)
                .run(context -> assertThat(context).hasFailed());
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://jokko.example", "http://localhost:4200"})
    void should_start_when_origin_is_exact(String origin) {
        runner.withPropertyValues("app.cors.allowed-origins=" + origin)
                .run(context -> assertThat(context).hasNotFailed());
    }

    @ParameterizedTest
    @ValueSource(strings = {"80", "70000", "*"})
    void should_refuse_to_start_when_admin_port_is_invalid(String port) {
        runner.withPropertyValues("app.cors.allowed-origins=https://jokko.example", "app.cors.port-admin=" + port)
                .run(context -> assertThat(context).hasFailed());
    }

    @EnableConfigurationProperties(CorsProperties.class)
    static class Properties {
    }
}
