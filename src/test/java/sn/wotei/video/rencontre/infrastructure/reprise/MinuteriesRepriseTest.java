package sn.wotei.video.rencontre.infrastructure.reprise;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import sn.wotei.video.rencontre.infrastructure.config.RencontreProperties;

class MinuteriesRepriseTest {

    private static final Duration DELAI = Duration.ofMillis(200);
    private static final Duration LONG = Duration.ofMinutes(1);
    private static final UUID VISITEUR = UUID.randomUUID();
    private static final UUID RENCONTRE = UUID.randomUUID();

    private final MinuteriesReprise minuteries = new MinuteriesReprise(
            new RencontreProperties(LONG, LONG, DELAI, LONG, LONG, LONG, 10), Clock.systemUTC());
    private final CountDownLatch expirations = new CountDownLatch(1);

    @AfterEach
    void arreter() {
        minuteries.arreter();
    }

    @Test
    void should_expire_once_then_refuse_resume() throws Exception {
        assertThat(minuteries.ouvrir(VISITEUR, RENCONTRE, expirations::countDown)).isTrue();

        assertThat(expirations.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(minuteries.fermer(VISITEUR, RENCONTRE)).isFalse();
    }

    @Test
    void should_never_expire_after_resume() throws Exception {
        minuteries.ouvrir(VISITEUR, RENCONTRE, expirations::countDown);

        assertThat(minuteries.enCours(VISITEUR, RENCONTRE)).isTrue();
        assertThat(minuteries.fermer(VISITEUR, RENCONTRE)).isTrue();
        assertThat(minuteries.enCours(VISITEUR, RENCONTRE)).isFalse();
        assertThat(minuteries.fermer(VISITEUR, RENCONTRE)).isFalse();
        assertThat(expirations.await(DELAI.toMillis() * 2, TimeUnit.MILLISECONDS)).isFalse();
    }

    @Test
    void should_keep_first_delay_when_connection_is_lost_again() {
        assertThat(minuteries.ouvrir(VISITEUR, RENCONTRE, expirations::countDown)).isTrue();
        assertThat(minuteries.ouvrir(VISITEUR, RENCONTRE, expirations::countDown)).isFalse();
    }
}
