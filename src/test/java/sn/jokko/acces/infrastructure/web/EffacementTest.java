package sn.jokko.acces.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.shared.domain.port.out.AdresseVisiteurPort;
import sn.jokko.shared.domain.port.out.SuspensionPort;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.Visiteurs;

@IntegrationTest
class EffacementTest {

    private static final String MOI = "/api/v1/acces/visiteurs/moi";
    private static final String CSRF = "XSRF-TOKEN";
    private static final String CODE = "$.code";
    private static final Duration HORS_DELAI = Duration.ofHours(1);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private CookieVisiteur cookies;

    @Autowired
    private SignalerUseCase signaler;

    @Autowired
    private AdresseVisiteurPort adresses;

    @Autowired
    private SuspensionPort suspensions;

    private Visiteurs visiteurs;
    private UUID moi;
    private UUID autre;

    @BeforeEach
    void setUp() {
        visiteurs = new Visiteurs(jdbc);
        moi = visiteurs.nouveau();
        autre = visiteurs.nouveau();
    }

    @Test
    void should_erase_visitor_and_participations_but_not_the_other_person() throws Exception {
        UUID rencontre = visiteurs.rencontre(moi, autre, Instant.now().minus(HORS_DELAI));

        effacer(moi).andExpect(status().isNoContent()).andExpect(cookie().maxAge(CookieVisiteur.NOM, 0));

        assertThat(compter("visiteur WHERE id = ?", moi)).isZero();
        assertThat(compter("participant_rencontre WHERE visiteur_id = ?", moi)).isZero();
        assertThat(compter("visiteur WHERE id = ?", autre)).isOne();
        assertThat(compter("participant_rencontre WHERE rencontre_id = ?", rencontre)).isOne();
        mockMvc.perform(get("/api/v1/acces").cookie(cookieDe(moi))).andExpect(jsonPath("$.pret").value(false));
    }

    @Test
    void should_accept_replay_and_unknown_visitor() throws Exception {
        effacer(moi).andExpect(status().isNoContent());
        effacer(moi).andExpect(status().isNoContent());
        mockMvc.perform(delete(MOI)).andExpect(status().isNoContent());
    }

    @Test
    void should_require_csrf_token() throws Exception {
        mockMvc.perform(delete(MOI).cookie(cookieDe(moi))).andExpect(status().isForbidden());

        assertThat(compter("visiteur WHERE id = ?", moi)).isOne();
    }

    @Test
    void should_refuse_during_suspension_and_keep_it() throws Exception {
        suspendre(moi, Instant.now().plus(Duration.ofHours(5)));

        effacer(moi).andExpect(status().isConflict()).andExpect(jsonPath(CODE).value("SUSPENSION_EN_COURS"))
                .andExpect(cookie().doesNotExist(CookieVisiteur.NOM));

        assertThat(suspensions.suspenduJusqua(moi)).isPresent();
        assertThat(compter("visiteur WHERE id = ?", moi)).isOne();
    }

    @Test
    void should_keep_finished_suspension_and_reports() throws Exception {
        suspendre(moi, Instant.now().minus(HORS_DELAI));
        UUID rencontre = visiteurs.rencontre(moi, autre, Instant.now());
        signaler.signaler(SignalerCommand.parPersonne(autre, rencontre, Motif.MINEUR));
        reculer(rencontre);

        effacer(moi).andExpect(status().isNoContent());

        assertThat(compter("sanction WHERE visiteur_id = ?", moi)).isOne();
        assertThat(compter("signalement WHERE cible_id = ? AND gel", moi)).isOne();
    }

    @Test
    void should_refuse_while_the_other_person_can_still_report() throws Exception {
        UUID rencontre = visiteurs.rencontre(moi, autre, Instant.now().minus(Duration.ofMinutes(5)));

        effacer(moi).andExpect(status().isConflict()).andExpect(jsonPath(CODE).value("RENCONTRE_RECENTE"));

        reculer(rencontre);
        effacer(moi).andExpect(status().isNoContent());
    }

    @Test
    void should_erase_even_when_new_rules_are_not_accepted() throws Exception {
        jdbc.sql("UPDATE visiteur SET regles_version = 'ancienne' WHERE id = ?").param(moi).update();
        adresses.retenir(moi, InetAddress.getByName("203.0.113.90"));

        effacer(moi).andExpect(status().isNoContent());

        assertThat(compter("visiteur WHERE id = ?", moi)).isZero();
    }

    private ResultActions effacer(UUID visiteur) throws Exception {
        return mockMvc.perform(
                delete(MOI).cookie(cookieDe(visiteur), new Cookie(CSRF, "jeton")).header("X-XSRF-TOKEN", "jeton"));
    }

    private Cookie cookieDe(UUID visiteur) {
        return new Cookie(CookieVisiteur.NOM, cookies.creer(visiteur).getValue());
    }

    private void suspendre(UUID visiteur, Instant fin) {
        OffsetDateTime date = fin.atOffset(ZoneOffset.UTC);
        jdbc.sql("INSERT INTO sanction (id, visiteur_id, rang, debut, fin) VALUES (?, ?, 1, ?, ?)")
                .params(UUID.randomUUID(), visiteur, date.minusHours(24), date).update();
    }

    private void reculer(UUID rencontre) {
        jdbc.sql("UPDATE rencontre SET demarree_le = demarree_le - INTERVAL '1 hour', "
                + "terminee_le = terminee_le - INTERVAL '1 hour' WHERE id = ?").param(rencontre).update();
    }

    private long compter(String table, UUID id) {
        return jdbc.sql("SELECT count(*) FROM " + table).param(id).query(Long.class).single();
    }
}
