package sn.wotei.video.shared.infrastructure.retention;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import sn.wotei.video.acces.domain.port.in.ReconnaitreVisiteurUseCase;
import sn.wotei.video.acces.infrastructure.scheduling.PurgeVisiteurs;
import sn.wotei.video.moderation.infrastructure.scheduling.PurgeModeration;
import sn.wotei.video.rencontre.infrastructure.scheduling.PurgeRencontres;
import sn.wotei.video.support.IntegrationTest;
import sn.wotei.video.support.Visiteurs;

@IntegrationTest
class PurgesTest {

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private PurgeVisiteurs purgeVisiteurs;

    @Autowired
    private PurgeRencontres purgeRencontres;

    @Autowired
    private PurgeModeration purgeModeration;

    @Autowired
    private SuppressionParLots suppression;

    @Autowired
    private ReconnaitreVisiteurUseCase reconnaitre;

    private Visiteurs visiteurs;

    @BeforeEach
    void setUp() {
        visiteurs = new Visiteurs(jdbc);
    }

    @Test
    void should_forget_inactive_visitor_but_keep_one_who_came_back() {
        UUID inactif = visiteurDepuis(91);
        UUID revenu = visiteurDepuis(91);
        reconnaitre.reconnaitre(revenu);

        purgeVisiteurs.purger();

        assertThat(existe("visiteur", inactif)).isFalse();
        assertThat(existe("visiteur", revenu)).isTrue();
    }

    @Test
    void should_delete_encounters_after_country_retention() {
        UUID ancienne = visiteurs.rencontre(visiteurs.nouveau(), visiteurs.nouveau(), ilYA(181));
        UUID recente = visiteurs.rencontre(visiteurs.nouveau(), visiteurs.nouveau(), ilYA(179));

        purgeRencontres.purger();

        assertThat(existe("rencontre", ancienne)).isFalse();
        assertThat(existe("rencontre", recente)).isTrue();
    }

    @Test
    void should_keep_frozen_evidence_and_reports_behind_a_sanction() {
        UUID sansSuite = signalement(UUID.randomUUID(), 31, false);
        UUID recent = signalement(UUID.randomUUID(), 29, false);
        UUID gele = signalement(UUID.randomUUID(), 400, true);
        UUID sanctionne = UUID.randomUUID();
        UUID lie = signalement(sanctionne, 60, false);
        UUID sanction = sanction(sanctionne, 58);

        purgeModeration.purger();

        assertThat(existe("signalement", sansSuite)).isFalse();
        assertThat(jdbc.sql("SELECT count(*) FROM message_signale WHERE signalement_id = ?")
                .param(sansSuite).query(Integer.class).single()).isZero();
        assertThat(existe("signalement", recent)).isTrue();
        assertThat(existe("signalement", gele)).isTrue();
        assertThat(existe("signalement", lie)).isTrue();
        assertThat(existe("sanction", sanction)).isTrue();
    }

    @Test
    void should_delete_old_sanction_with_its_reports_unless_contest_is_open() {
        UUID oubliee = UUID.randomUUID();
        UUID signalement = signalement(oubliee, 101, false);
        UUID sanction = sanction(oubliee, 100);
        UUID contestee = sanction(UUID.randomUUID(), 100);
        jdbc.sql("INSERT INTO contestation (id, sanction_id, texte, statut, cree_le) VALUES (?, ?, 'x', 'OUVERTE', now())")
                .params(UUID.randomUUID(), contestee).update();

        purgeModeration.purger();

        assertThat(existe("sanction", sanction)).isFalse();
        assertThat(existe("signalement", signalement)).isFalse();
        assertThat(existe("sanction", contestee)).isTrue();
    }

    @Test
    void should_delete_everything_even_when_there_is_more_than_one_batch() {
        jdbc.sql("""
                INSERT INTO journal_admin (action, cible_id, fait_le)
                SELECT 'TEST', gen_random_uuid(), now() - interval '400 days' FROM generate_series(1, 2500)""").update();

        int total = suppression.supprimer("test", """
                DELETE FROM journal_admin WHERE id IN (
                    SELECT id FROM journal_admin WHERE fait_le < :limite LIMIT :lot)""", Duration.ofDays(365));

        assertThat(total).isGreaterThanOrEqualTo(2500);
    }

    private UUID visiteurDepuis(int jours) {
        UUID id = visiteurs.nouveau();
        jdbc.sql("UPDATE visiteur SET vu_le = ? WHERE id = ?")
                .params(ilYA(jours).atOffset(ZoneOffset.UTC), id).update();
        return id;
    }

    private UUID signalement(UUID cible, int jours, boolean gel) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO signalement (id, rencontre_id, auteur_id, cible_id, motif, auteur_fiable, gel, cree_le)
                        VALUES (?, ?, ?, ?, 'SPAM', true, ?, ?)""")
                .params(id, UUID.randomUUID(), UUID.randomUUID(), cible, gel, ilYA(jours).atOffset(ZoneOffset.UTC))
                .update();
        jdbc.sql("INSERT INTO message_signale (signalement_id, rang, auteur_id, texte, envoye_le) VALUES (?, 0, ?, 'x', now())")
                .params(id, cible).update();
        return id;
    }

    /** Sanction d'un jour, finie depuis tant de jours. */
    private UUID sanction(UUID visiteur, int finieDepuis) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO sanction (id, visiteur_id, rang, debut, fin) VALUES (?, ?, 1, ?, ?)")
                .params(id, visiteur, ilYA(finieDepuis + 1).atOffset(ZoneOffset.UTC),
                        ilYA(finieDepuis).atOffset(ZoneOffset.UTC))
                .update();
        return id;
    }

    private boolean existe(String table, UUID id) {
        return jdbc.sql("SELECT count(*) FROM " + table + " WHERE id = ?").param(id).query(Integer.class).single() == 1;
    }

    private static Instant ilYA(int jours) {
        return Instant.now().minus(Duration.ofDays(jours));
    }
}
