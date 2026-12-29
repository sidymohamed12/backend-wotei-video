package sn.jokko.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import sn.jokko.moderation.infrastructure.config.ImagesProperties;
import sn.jokko.rencontre.infrastructure.config.RencontreProperties;

/** Les réglages du .env, lus à travers le vrai application.yml. */
class ReglagesEnvTest {

    private final ApplicationContextRunner contexte = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(Reglages.class)
            .withPropertyValues("ANALYSE_MEDIA_TOKEN=jeton-de-test");

    @Test
    void should_reunite_at_once_and_use_default_severity_when_nothing_is_set() {
        contexte.run(context -> {
            assertThat(context.getBean(RencontreProperties.class).attenteAvantDeSeRecroiser()).isZero();
            assertThat(context.getBean(ImagesProperties.class).seuilFlou()).isEqualTo(0.25);
        });
    }

    @Test
    void should_reunite_at_once_when_delay_is_left_empty() {
        contexte.withPropertyValues("RENCONTRE_RECROISER_MINUTES=").run(context ->
                assertThat(context.getBean(RencontreProperties.class).attenteAvantDeSeRecroiser()).isZero());
    }

    @Test
    void should_read_delay_in_minutes_and_severity() {
        contexte.withPropertyValues("RENCONTRE_RECROISER_MINUTES=5", "SEUIL_SEVERITE=0.4").run(context -> {
            assertThat(context.getBean(RencontreProperties.class).attenteAvantDeSeRecroiser())
                    .isEqualTo(Duration.ofMinutes(5));
            assertThat(context.getBean(ImagesProperties.class).seuilFlou()).isEqualTo(0.4);
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"RENCONTRE_RECROISER_MINUTES=-1", "RENCONTRE_RECROISER_MINUTES=5m", "SEUIL_SEVERITE=0,6"})
    void should_refuse_to_start_when_value_is_invalid(String reglage) {
        contexte.withPropertyValues(reglage).run(context -> assertThat(context).hasFailed());
    }

    @ParameterizedTest
    @CsvSource({
        "http://10.204.0.2:8000, http://analyse-media:8000, true",
        "http://analyse-media:8000, http://analyse-media:8000, false",
        "http://analyse-media:8000, '', false"})
    void should_plan_a_fallback_only_when_analysis_runs_elsewhere(String url, String secours, boolean attendu) {
        contexte.withPropertyValues("ANALYSE_MEDIA_URL=" + url, "ANALYSE_MEDIA_URL_SECOURS=" + secours)
                .run(context -> assertThat(context.getBean(ImagesProperties.class).avecSecours()).isEqualTo(attendu));
    }

    @Configuration
    @EnableConfigurationProperties({RencontreProperties.class, ImagesProperties.class})
    static class Reglages {
    }
}
