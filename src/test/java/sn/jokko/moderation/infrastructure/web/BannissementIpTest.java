package sn.jokko.moderation.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.shared.domain.port.out.AdresseVisiteurPort;
import sn.jokko.shared.domain.port.out.SuspensionPort;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.Visiteurs;

/** Réglé par les variables d'environnement : 2 signalements, 48 heures. */
@IntegrationTest
@TestPropertySource(properties = {"SIGNALEMENTS_AVANT_BANNISSEMENT=2", "BANNISSEMENT_HEURES=48"})
class BannissementIpTest {

    private static final String IP_CIBLE = "203.0.113.10";

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private SignalerUseCase signaler;

    @Autowired
    private SuspensionPort suspensions;

    @Autowired
    private AdresseVisiteurPort adresses;

    private Visiteurs visiteurs;
    private UUID cible;

    @BeforeEach
    void setUp() throws UnknownHostException {
        jdbc.sql("DELETE FROM sanction").update();
        jdbc.sql("DELETE FROM signalement").update();
        jdbc.sql("UPDATE visiteur SET ip_empreinte = NULL").update();
        visiteurs = new Visiteurs(jdbc);
        cible = depuis(IP_CIBLE);
    }

    @Test
    void should_ban_after_configured_number_of_reports_for_configured_hours() throws Exception {
        signaler(depuis("198.51.100.1"), cible);
        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();

        signaler(depuis("198.51.100.2"), cible);

        assertThat(suspensions.suspenduJusqua(cible).orElseThrow()).isBetween(
                Instant.now().plus(Duration.ofHours(47)), Instant.now().plus(Duration.ofHours(49)));
    }

    @Test
    void should_keep_ban_when_cookies_are_cleared() throws Exception {
        bannirCible();

        assertThat(suspensions.suspenduJusqua(depuis(IP_CIBLE))).as("même adresse, nouveau visiteur").isPresent();
        assertThat(suspensions.suspenduJusqua(depuis("203.0.113.11"))).as("autre adresse").isEmpty();
    }

    @Test
    void should_keep_ban_when_network_changes() throws Exception {
        bannirCible();

        adresses.retenir(cible, InetAddress.getByName("192.0.2.77"));

        assertThat(suspensions.suspenduJusqua(cible)).isPresent();
    }

    @Test
    void should_add_up_reports_against_same_address() throws Exception {
        signaler(depuis("198.51.100.1"), cible);
        UUID memeMachine = depuis(IP_CIBLE);

        signaler(depuis("198.51.100.2"), memeMachine);

        assertThat(suspensions.suspenduJusqua(memeMachine)).isPresent();
        assertThat(suspensions.suspenduJusqua(cible)).isPresent();
    }

    @Test
    void should_count_one_machine_once_even_with_several_cookies() throws Exception {
        for (int i = 0; i < 4; i++) {
            signaler(depuis("198.51.100.1"), cible);
        }

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
    }

    @Test
    void should_not_ban_reporter_who_shares_address_with_reported_person() throws Exception {
        signaler(depuis(IP_CIBLE), cible);
        signaler(depuis("198.51.100.1"), cible);

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
    }

    @Test
    void should_not_ban_neighbours_on_shared_address() throws Exception {
        depuisAvecRencontre(IP_CIBLE);
        depuisAvecRencontre(IP_CIBLE);

        bannirCible();

        assertThat(suspensions.suspenduJusqua(cible)).as("la personne signalée").isPresent();
        assertThat(suspensions.suspenduJusqua(depuis(IP_CIBLE))).as("son voisin").isEmpty();
    }

    @Test
    void should_not_add_up_reports_against_neighbours_on_shared_address() throws Exception {
        UUID voisin = depuisAvecRencontre(IP_CIBLE);
        depuisAvecRencontre(IP_CIBLE);

        signaler(depuis("198.51.100.1"), cible);
        signaler(depuis("198.51.100.2"), voisin);

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
        assertThat(suspensions.suspenduJusqua(voisin)).isEmpty();
    }

    @Test
    void should_free_neighbours_when_banned_address_turns_out_to_be_shared() throws Exception {
        bannirCible();
        depuisAvecRencontre(IP_CIBLE);
        depuisAvecRencontre(IP_CIBLE);

        assertThat(suspensions.suspenduJusqua(depuis(IP_CIBLE))).isEmpty();
        assertThat(suspensions.suspenduJusqua(cible)).isPresent();
    }

    @Test
    void should_keep_address_ban_when_cookies_are_cleared_many_times() throws Exception {
        bannirCible();

        for (int i = 0; i < 5; i++) {
            assertThat(suspensions.suspenduJusqua(depuis(IP_CIBLE))).isPresent();
        }
    }

    @Test
    void should_forget_neighbours_after_a_day() throws Exception {
        UUID ancien = depuis(IP_CIBLE);
        UUID autreAncien = depuis(IP_CIBLE);
        visiteurs.rencontre(ancien, autreAncien, Instant.now().minus(Duration.ofHours(25)));

        bannirCible();

        assertThat(suspensions.suspenduJusqua(depuis(IP_CIBLE))).isPresent();
    }

    @Test
    void should_recognise_ipv6_connection_whatever_its_last_half() throws Exception {
        String premiere = empreinte("2001:db8:1:2::1");

        assertThat(empreinte("2001:db8:1:2:aaaa:bbbb:cccc:dddd")).isEqualTo(premiere);
        assertThat(empreinte("2001:db8:1:3::1")).isNotEqualTo(premiere);
        assertThat(empreinte(IP_CIBLE)).doesNotContain(IP_CIBLE);
    }

    private void bannirCible() throws UnknownHostException {
        signaler(depuis("198.51.100.1"), cible);
        signaler(depuis("198.51.100.2"), cible);
    }

    private void signaler(UUID auteur, UUID vise) {
        signaler.signaler(SignalerCommand.parPersonne(
                auteur, visiteurs.rencontre(auteur, vise, Instant.now()), Motif.AUTRE));
    }

    private UUID depuisAvecRencontre(String ip) throws UnknownHostException {
        UUID visiteur = depuis(ip);
        visiteurs.rencontre(visiteur, visiteurs.nouveau(), Instant.now());
        return visiteur;
    }

    private UUID depuis(String ip) throws UnknownHostException {
        UUID visiteur = visiteurs.nouveau();
        adresses.retenir(visiteur, InetAddress.getByName(ip));
        return visiteur;
    }

    private String empreinte(String ip) throws UnknownHostException {
        return adresses.empreinteDe(depuis(ip)).orElseThrow();
    }
}
