package sn.jokko.moderation.infrastructure.images;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.jokko.moderation.domain.exception.ImageInvalideException;
import sn.jokko.moderation.domain.port.out.ClassifieurImagePort;
import sn.jokko.shared.domain.exception.IndisponibleException;

class ClassifieurAvecSecoursTest {

    private static final byte[] IMAGE = {1, 2, 3};
    private static final double NOTE_SECOND = 0.1;
    private static final double NOTE_ICI = 0.2;
    private static final Instant DEPART = Instant.parse("2026-12-29T12:00:00Z");

    private final ClassifieurImagePort second = mock(ClassifieurImagePort.class);
    private final ClassifieurImagePort ici = mock(ClassifieurImagePort.class);
    private final Clock clock = mock(Clock.class);
    private final ClassifieurAvecSecours classifieur = new ClassifieurAvecSecours(second, ici, clock);

    @BeforeEach
    void preparer() {
        when(clock.instant()).thenReturn(DEPART);
        when(ici.noterNudite(any())).thenReturn(NOTE_ICI);
        when(second.noterNudite(any())).thenReturn(NOTE_SECOND);
    }

    @Test
    void should_use_second_server_when_it_works() {
        assertThat(classifieur.noterNudite(IMAGE)).isEqualTo(NOTE_SECOND);
        verify(ici, never()).noterNudite(any());
    }

    @Test
    void should_analyse_here_without_losing_the_image_when_second_server_fails() {
        tomberEnPanne();

        assertThat(classifieur.noterNudite(IMAGE)).isEqualTo(NOTE_ICI);
    }

    @Test
    void should_not_wait_for_second_server_during_the_pause() {
        tomberEnPanne();
        classifieur.noterNudite(IMAGE);
        when(clock.instant()).thenReturn(DEPART.plus(ClassifieurAvecSecours.PAUSE).minusMillis(1));

        assertThat(classifieur.noterNudite(IMAGE)).isEqualTo(NOTE_ICI);
        verify(second, times(1)).noterNudite(any());
    }

    @Test
    void should_come_back_to_second_server_once_repaired() {
        tomberEnPanne();
        classifieur.noterNudite(IMAGE);
        reparer();
        when(clock.instant()).thenReturn(DEPART.plus(ClassifieurAvecSecours.PAUSE));

        assertThat(classifieur.noterNudite(IMAGE)).isEqualTo(NOTE_SECOND);
        assertThat(classifieur.noterNudite(IMAGE)).isEqualTo(NOTE_SECOND);
    }

    @Test
    void should_pause_again_when_second_server_is_still_down() {
        tomberEnPanne();
        classifieur.noterNudite(IMAGE);
        when(clock.instant()).thenReturn(DEPART.plus(ClassifieurAvecSecours.PAUSE));

        assertThat(classifieur.noterNudite(IMAGE)).isEqualTo(NOTE_ICI);
        assertThat(classifieur.noterNudite(IMAGE)).isEqualTo(NOTE_ICI);
        verify(second, times(2)).noterNudite(any());
    }

    @Test
    void should_send_only_one_image_to_check_the_second_server() throws Exception {
        tomberEnPanne();
        classifieur.noterNudite(IMAGE);
        when(clock.instant()).thenReturn(DEPART.plus(ClassifieurAvecSecours.PAUSE));
        CountDownLatch essaiCommence = new CountDownLatch(1);
        CountDownLatch finDeLEssai = new CountDownLatch(1);
        doAnswer(appel -> {
            essaiCommence.countDown();
            finDeLEssai.await(5, TimeUnit.SECONDS);
            return NOTE_SECOND;
        }).when(second).noterNudite(any());

        try (ExecutorService fils = Executors.newSingleThreadExecutor()) {
            Future<Double> essai = fils.submit(() -> classifieur.noterNudite(IMAGE));
            assertThat(essaiCommence.await(5, TimeUnit.SECONDS)).isTrue();

            assertThat(classifieur.noterNudite(IMAGE)).isEqualTo(NOTE_ICI);

            finDeLEssai.countDown();
            assertThat(essai.get(5, TimeUnit.SECONDS)).isEqualTo(NOTE_SECOND);
        }
    }

    @Test
    void should_not_move_overload_to_this_server() {
        when(second.noterNudite(any())).thenThrow(new AnalyseSurchargeeException());

        assertThatThrownBy(() -> classifieur.noterNudite(IMAGE)).isInstanceOf(AnalyseSurchargeeException.class);
        verify(ici, never()).noterNudite(any());
    }

    @Test
    void should_not_retry_an_unreadable_image() {
        when(second.noterNudite(any())).thenThrow(new ImageInvalideException());

        assertThatThrownBy(() -> classifieur.noterNudite(IMAGE)).isInstanceOf(ImageInvalideException.class);
        verify(ici, never()).noterNudite(any());
    }

    @Test
    void should_never_invent_a_score_when_both_fail() {
        tomberEnPanne();
        when(ici.noterNudite(any())).thenThrow(new IndisponibleException("panne ici"));

        assertThatThrownBy(() -> classifieur.noterNudite(IMAGE)).isInstanceOf(IndisponibleException.class);
    }

    private void tomberEnPanne() {
        when(second.noterNudite(any())).thenThrow(new IndisponibleException("panne"));
    }

    private void reparer() {
        doReturn(NOTE_SECOND).when(second).noterNudite(any());
    }
}
