package sn.jokko.acces.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import sn.jokko.acces.domain.command.EntrerCommand;
import sn.jokko.acces.domain.command.EntrerCommand.Conditions;
import sn.jokko.acces.domain.exception.InvitationInvalideException;
import sn.jokko.acces.domain.exception.MajoriteRequiseException;
import sn.jokko.acces.domain.exception.ReglesPerimeesException;
import sn.jokko.acces.domain.exception.VerificationRefuseeException;
import sn.jokko.acces.domain.model.Visiteur;
import sn.jokko.acces.domain.port.out.AntiRobotPort;
import sn.jokko.acces.domain.port.out.ReglesAccesPort;
import sn.jokko.acces.domain.port.out.VisiteurRepository;
import sn.jokko.shared.domain.exception.PaysFermeException;
import sn.jokko.shared.domain.port.out.PaysOuvertPort;

class EntrerUseCaseImplTest {

    private static final String VERSION = "2026-12-30";
    private static final String PAYS = "SN";
    private static final String JETON = "jeton";
    private static final String CODE = "DAKAR";
    private static final Instant MAINTENANT = Instant.parse("2026-12-25T20:00:00Z");
    private static final Conditions ACCEPTEES = new Conditions(VERSION, true);

    private final VisiteurRepository visiteurs = mock(VisiteurRepository.class);
    private final ReglesAccesPort regles = mock(ReglesAccesPort.class);
    private final PaysOuvertPort pays = mock(PaysOuvertPort.class);
    private final AntiRobotPort antiRobot = mock(AntiRobotPort.class);
    private final EntrerUseCaseImpl entrer = new EntrerUseCaseImpl(
            visiteurs, regles, pays, antiRobot, Clock.fixed(MAINTENANT, ZoneOffset.UTC));

    @BeforeEach
    void setUp() {
        when(regles.versionEnVigueur()).thenReturn(VERSION);
        when(regles.accepteInvitation(CODE)).thenReturn(true);
        when(regles.consommerInvitation(CODE)).thenReturn(true);
        when(pays.estOuvert(PAYS)).thenReturn(true);
        when(antiRobot.estHumain(JETON)).thenReturn(true);
    }

    @Test
    void should_create_visitor_when_everything_is_accepted() {
        Visiteur visiteur = entrer.entrer(commande(null, ACCEPTEES, PAYS, JETON, CODE));

        assertThat(visiteur.reglesAccepteesLe()).isEqualTo(MAINTENANT);
        assertThat(visiteur.aAccepte(VERSION)).isTrue();
        verify(visiteurs).enregistrer(visiteur);
    }

    @Test
    void should_keep_identity_without_new_checks_when_visitor_is_known() {
        UUID id = UUID.randomUUID();
        when(visiteurs.trouver(id)).thenReturn(Optional.of(new Visiteur(id, PAYS, "2020-01", Instant.EPOCH)));

        Visiteur visiteur = entrer.entrer(commande(id, ACCEPTEES, PAYS, null, null));

        assertThat(visiteur.id()).isEqualTo(id);
        assertThat(visiteur.reglesVersion()).isEqualTo(VERSION);
        verifyNoInteractions(antiRobot);
    }

    @Test
    void should_check_again_when_cookie_points_to_nobody() {
        EntrerCommand commande = commande(UUID.randomUUID(), ACCEPTEES, PAYS, "faux", CODE);

        assertThatThrownBy(() -> entrer.entrer(commande)).isInstanceOf(VerificationRefuseeException.class);
        verify(visiteurs, never()).enregistrer(any());
    }

    @Test
    void should_refuse_declared_minor() {
        EntrerCommand commande = commande(null, new Conditions(VERSION, false), PAYS, JETON, CODE);

        assertThatThrownBy(() -> entrer.entrer(commande)).isInstanceOf(MajoriteRequiseException.class);
    }

    @Test
    void should_refuse_outdated_rules() {
        EntrerCommand commande = commande(null, new Conditions("2020-01", true), PAYS, JETON, CODE);

        assertThatThrownBy(() -> entrer.entrer(commande)).isInstanceOf(ReglesPerimeesException.class);
    }

    @Test
    void should_refuse_closed_country() {
        EntrerCommand commande = commande(null, ACCEPTEES, "FR", JETON, CODE);

        assertThatThrownBy(() -> entrer.entrer(commande)).isInstanceOf(PaysFermeException.class);
    }

    @Test
    void should_not_consume_antibot_token_when_invitation_is_wrong() {
        EntrerCommand commande = commande(null, ACCEPTEES, PAYS, JETON, "faux");

        assertThatThrownBy(() -> entrer.entrer(commande)).isInstanceOf(InvitationInvalideException.class);
        verifyNoInteractions(antiRobot);
    }

    @Test
    void should_not_use_up_invitation_when_antibot_refuses() {
        EntrerCommand commande = commande(null, ACCEPTEES, PAYS, "faux", CODE);

        assertThatThrownBy(() -> entrer.entrer(commande)).isInstanceOf(VerificationRefuseeException.class);
        verify(regles, never()).consommerInvitation(any());
    }

    @Test
    void should_refuse_when_invitation_was_just_used_up() {
        when(regles.consommerInvitation(CODE)).thenReturn(false);
        EntrerCommand commande = commande(null, ACCEPTEES, PAYS, JETON, CODE);

        assertThatThrownBy(() -> entrer.entrer(commande)).isInstanceOf(InvitationInvalideException.class);
        verify(visiteurs, never()).enregistrer(any());
    }

    private static EntrerCommand commande(UUID id, Conditions conditions, String pays, String jeton, String code) {
        return new EntrerCommand(id, conditions, pays, jeton, code);
    }
}
