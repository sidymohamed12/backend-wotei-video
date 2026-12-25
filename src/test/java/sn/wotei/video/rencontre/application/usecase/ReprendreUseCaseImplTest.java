package sn.wotei.video.rencontre.application.usecase;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonAnnoncee;
import sn.wotei.video.rencontre.domain.model.RaisonFin;
import sn.wotei.video.rencontre.domain.model.Role;
import sn.wotei.video.rencontre.domain.port.in.TerminerRencontreUseCase;
import sn.wotei.video.rencontre.domain.port.out.FileAttentePort;
import sn.wotei.video.rencontre.domain.port.out.NotificationRencontrePort;
import sn.wotei.video.rencontre.domain.port.out.ReprisesPort;

class ReprendreUseCaseImplTest {

    private static final Duration DELAI = Duration.ofSeconds(10);
    private static final UUID MOI = UUID.randomUUID();
    private static final UUID PAIR = UUID.randomUUID();
    private static final UUID RENCONTRE = UUID.randomUUID();
    private static final Participation PARTICIPATION =
            new Participation(RENCONTRE, MOI, PAIR, Role.INITIATEUR, "SN");

    private final FileAttentePort file = mock(FileAttentePort.class);
    private final ReprisesPort reprises = mock(ReprisesPort.class);
    private final NotificationRencontrePort notifications = mock(NotificationRencontrePort.class);
    private final TerminerRencontreUseCase terminer = mock(TerminerRencontreUseCase.class);
    private final ReprendreUseCaseImpl reprendre =
            new ReprendreUseCaseImpl(file, reprises, notifications, terminer);

    @BeforeEach
    void setUp() {
        when(file.participationEnCours(MOI)).thenReturn(Optional.of(PARTICIPATION));
        when(reprises.delai()).thenReturn(DELAI);
        when(reprises.ouvrir(any(), any(), any())).thenReturn(true);
        when(reprises.fermer(MOI, RENCONTRE)).thenReturn(true);
        when(notifications.pairRevenu(any())).thenReturn(true);
    }

    @Test
    void should_warn_pair_then_end_only_when_delay_expires() {
        reprendre.suspendre(MOI);

        ArgumentCaptor<Runnable> expiration = ArgumentCaptor.forClass(Runnable.class);
        verify(reprises).ouvrir(eq(MOI), eq(RENCONTRE), expiration.capture());
        verify(file).quitter(MOI);
        verify(notifications).pairInstable(PARTICIPATION.vueDuPair(), DELAI);
        verifyNoInteractions(terminer);

        expiration.getValue().run();

        verify(terminer).terminer(MOI, RENCONTRE, RaisonFin.DECONNEXION);
    }

    @Test
    void should_not_warn_pair_twice_when_already_suspended() {
        when(reprises.ouvrir(any(), any(), any())).thenReturn(false);

        reprendre.suspendre(MOI);

        verify(notifications, never()).pairInstable(any(), any());
    }

    @Test
    void should_only_leave_queue_when_not_in_encounter() {
        reprendre.suspendre(PAIR);

        verify(file).quitter(PAIR);
        verifyNoInteractions(reprises, notifications);
    }

    @Test
    void should_resume_and_tell_pair() {
        reprendre.reprendre(MOI, RENCONTRE);

        verify(notifications).repriseAcceptee(PARTICIPATION, true);
        verify(notifications).pairRevenu(PARTICIPATION.vueDuPair());
        verify(reprises, never()).ouvrir(any(), any(), any());
    }

    @Test
    void should_give_pair_its_own_delay_when_server_has_restarted() {
        when(notifications.pairRevenu(PARTICIPATION.vueDuPair())).thenReturn(false);

        reprendre.reprendre(MOI, RENCONTRE);

        verify(reprises).ouvrir(eq(PAIR), eq(RENCONTRE), any());
        verify(notifications).repriseAcceptee(PARTICIPATION, false);
    }

    @Test
    void should_announce_a_single_return_when_both_were_lost() {
        when(reprises.enCours(PAIR, RENCONTRE)).thenReturn(true);

        reprendre.reprendre(MOI, RENCONTRE);

        verify(notifications).repriseAcceptee(PARTICIPATION, false);
        verify(notifications, never()).pairRevenu(any());
    }

    @Test
    void should_not_disturb_pair_when_resume_is_sent_twice() {
        when(reprises.fermer(MOI, RENCONTRE)).thenReturn(false);

        reprendre.reprendre(MOI, RENCONTRE);

        verify(notifications).repriseAcceptee(PARTICIPATION, true);
        verify(notifications, never()).pairRevenu(any());
    }

    @Test
    void should_announce_end_when_encounter_is_over() {
        UUID terminee = UUID.randomUUID();

        reprendre.reprendre(MOI, terminee);

        verify(notifications).rencontreTerminee(MOI, terminee, RaisonAnnoncee.PAIR_DECONNECTE);
        verify(notifications, never()).repriseAcceptee(any(), anyBoolean());
    }

    @Test
    void should_end_only_a_suspended_encounter_when_looking_for_someone_else() {
        when(reprises.fermer(MOI, RENCONTRE)).thenReturn(true, false);

        reprendre.renoncer(MOI);
        reprendre.renoncer(MOI);

        verify(terminer).terminer(MOI, RENCONTRE, RaisonFin.DECONNEXION);
    }
}
