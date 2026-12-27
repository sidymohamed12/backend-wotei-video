package sn.jokko.rencontre.application.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import sn.jokko.shared.domain.exception.PaysFermeException;
import sn.jokko.rencontre.domain.exception.RencontreInactiveException;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.model.RaisonAnnoncee;
import sn.jokko.rencontre.domain.model.RaisonFin;
import sn.jokko.rencontre.domain.model.Recherche;
import sn.jokko.rencontre.domain.model.Role;
import sn.jokko.rencontre.domain.model.TypeAppel;
import sn.jokko.rencontre.domain.port.out.FileAttentePort;
import sn.jokko.rencontre.domain.port.out.NotificationRencontrePort;
import sn.jokko.shared.domain.port.out.PaysOuvertPort;
import sn.jokko.rencontre.domain.port.out.RencontreRepository;
import sn.jokko.rencontre.domain.port.out.ReprisesPort;
import sn.jokko.rencontre.domain.port.out.ServeursIcePort;

class RencontreUseCasesTest {

    private static final String PAYS = "SN";
    private static final Recherche VOCAL = new Recherche(PAYS, TypeAppel.VOCAL);
    private static final Instant MAINTENANT = Instant.parse("2026-12-25T20:00:00Z");
    private static final UUID MOI = UUID.randomUUID();
    private static final UUID PAIR = UUID.randomUUID();
    private static final UUID RENCONTRE = UUID.randomUUID();
    private static final Participation PARTICIPATION =
            new Participation(RENCONTRE, MOI, PAIR, Role.INITIATEUR, PAYS, "FR");

    private final FileAttentePort file = mock(FileAttentePort.class);
    private final PaysOuvertPort pays = mock(PaysOuvertPort.class);
    private final RencontreRepository rencontres = mock(RencontreRepository.class);
    private final NotificationRencontrePort notifications = mock(NotificationRencontrePort.class);
    private final ReprisesPort reprises = mock(ReprisesPort.class);
    private final ServeursIcePort serveursIce = mock(ServeursIcePort.class);
    private final Clock clock = Clock.fixed(MAINTENANT, ZoneOffset.UTC);

    private final TerminerRencontreUseCaseImpl terminer =
            new TerminerRencontreUseCaseImpl(file, rencontres, notifications, reprises, clock);
    private final RejoindreFileUseCaseImpl rejoindre =
            new RejoindreFileUseCaseImpl(file, pays, rencontres, notifications, terminer, clock);
    private final EchangerUseCaseImpl echanger = new EchangerUseCaseImpl(file, serveursIce);

    @BeforeEach
    void setUp() {
        when(pays.estOuvert(PAYS)).thenReturn(true);
        when(notifications.appariementTrouve(any())).thenReturn(true);
    }

    @Test
    void should_refuse_closed_country() {
        assertThatThrownBy(() -> rejoindre.rejoindre(MOI, new Recherche("FR", TypeAppel.VIDEO))).isInstanceOf(PaysFermeException.class);

        verifyNoInteractions(file, notifications);
    }

    @Test
    void should_announce_waiting_before_matching() {
        when(file.apparier(eq(MOI), eq(VOCAL), any())).thenReturn(Optional.of(PARTICIPATION));

        rejoindre.rejoindre(MOI, VOCAL);

        InOrder ordre = inOrder(notifications, rencontres);
        ordre.verify(notifications).enAttente(MOI);
        ordre.verify(rencontres).enregistrer(PARTICIPATION, MAINTENANT);
        ordre.verify(notifications).appariementTrouve(PARTICIPATION);
        ordre.verify(notifications).appariementTrouve(PARTICIPATION.vueDuPair());
    }

    @Test
    void should_ignore_double_click_when_already_matched() {
        when(file.participationEnCours(MOI)).thenReturn(Optional.of(PARTICIPATION));

        rejoindre.rejoindre(MOI, VOCAL);

        verify(file, never()).apparier(any(), any(), any());
    }

    @Test
    void should_end_at_once_when_pair_has_just_left() {
        when(file.apparier(eq(MOI), eq(VOCAL), any())).thenReturn(Optional.of(PARTICIPATION));
        when(notifications.appariementTrouve(PARTICIPATION.vueDuPair())).thenReturn(false);
        when(file.participationEnCours(PAIR)).thenReturn(Optional.of(PARTICIPATION.vueDuPair()));
        when(rencontres.terminer(RENCONTRE, RaisonFin.DECONNEXION, MAINTENANT)).thenReturn(true);

        rejoindre.rejoindre(MOI, VOCAL);

        verify(notifications).rencontreTerminee(MOI, RENCONTRE, RaisonAnnoncee.PAIR_DECONNECTE);
    }

    @Test
    void should_free_both_visitors_when_database_fails() {
        when(file.apparier(eq(MOI), eq(VOCAL), any())).thenReturn(Optional.of(PARTICIPATION));
        doThrow(new IllegalStateException("base arrêtée")).when(rencontres).enregistrer(any(), any());

        rejoindre.rejoindre(MOI, VOCAL);

        verify(file).liberer(PARTICIPATION, true);
        verify(notifications).rencontreTerminee(MOI, RENCONTRE, RaisonAnnoncee.ERREUR_SERVEUR);
        verify(notifications).rencontreTerminee(PAIR, RENCONTRE, RaisonAnnoncee.ERREUR_SERVEUR);
        verify(notifications, never()).appariementTrouve(any());
    }

    @Test
    void should_retry_matching_on_heartbeat_only_when_waiting() {
        when(file.prolonger(MOI)).thenReturn(Optional.of(VOCAL));

        rejoindre.maintenir(MOI);
        rejoindre.maintenir(PAIR);

        verify(file).apparier(eq(MOI), eq(VOCAL), any());
        verify(file, never()).apparier(eq(PAIR), any(), any());
    }

    @Test
    void should_never_end_new_encounter_when_next_arrives_late() {
        when(file.participationEnCours(MOI)).thenReturn(Optional.of(PARTICIPATION));
        UUID ancienne = UUID.randomUUID();

        terminer.terminer(MOI, ancienne, RaisonFin.SUIVANT);

        verifyNoInteractions(rencontres);
        verify(file, never()).liberer(any(), eq(true));
        verify(notifications).rencontreTerminee(MOI, ancienne, RaisonAnnoncee.SUIVANT);
    }

    @Test
    void should_notify_pair_once_when_both_click_next() {
        when(file.participationEnCours(MOI)).thenReturn(Optional.of(PARTICIPATION));
        when(file.participationEnCours(PAIR)).thenReturn(Optional.of(PARTICIPATION.vueDuPair()));
        when(rencontres.terminer(any(), any(), any())).thenReturn(true, false);

        terminer.terminer(MOI, RENCONTRE, RaisonFin.SUIVANT);
        terminer.terminer(PAIR, RENCONTRE, RaisonFin.SUIVANT);

        verify(notifications).rencontreTerminee(PAIR, RENCONTRE, RaisonAnnoncee.PAIR_PARTI);
        verify(notifications, never()).rencontreTerminee(MOI, RENCONTRE, RaisonAnnoncee.PAIR_PARTI);
    }

    @Test
    void should_leave_queue_and_encounter_when_connection_is_lost() {
        when(file.participationEnCours(MOI)).thenReturn(Optional.of(PARTICIPATION));
        when(rencontres.terminer(RENCONTRE, RaisonFin.DECONNEXION, MAINTENANT)).thenReturn(true);

        terminer.deconnecter(MOI);

        verify(file).quitter(MOI);
        verify(file).liberer(PARTICIPATION, false);
        verify(reprises).fermer(MOI, RENCONTRE);
        verify(reprises).fermer(PAIR, RENCONTRE);
        verify(notifications).rencontreTerminee(PAIR, RENCONTRE, RaisonAnnoncee.PAIR_DECONNECTE);
    }

    @Test
    void should_not_give_relay_access_outside_own_encounter() {
        when(file.participationEnCours(MOI)).thenReturn(Optional.of(PARTICIPATION));
        UUID tierce = UUID.randomUUID();

        assertThatThrownBy(() -> echanger.obtenir(MOI, tierce)).isInstanceOf(RencontreInactiveException.class);

        verifyNoInteractions(serveursIce);
    }
}
