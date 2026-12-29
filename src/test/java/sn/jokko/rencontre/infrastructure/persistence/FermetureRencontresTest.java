package sn.jokko.rencontre.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.model.Recherche;
import sn.jokko.rencontre.domain.model.TypeAppel;
import sn.jokko.rencontre.domain.port.in.FermerRencontresAbandonneesUseCase;
import sn.jokko.rencontre.domain.port.out.FileAttentePort;
import sn.jokko.rencontre.domain.port.out.RencontreRepository;
import sn.jokko.support.IntegrationTest;

/** Le serveur s'est arrêté pendant des appels : seul l'état dans Redis dit qui est encore là. */
@IntegrationTest
class FermetureRencontresTest {

    private static final Recherche RECHERCHE = new Recherche("SN", TypeAppel.VIDEO);

    @Autowired
    private FermerRencontresAbandonneesUseCase fermer;

    @Autowired
    private FileAttentePort file;

    @Autowired
    private RencontreRepository rencontres;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void setUp() {
        redis.execute((RedisCallback<Void>) connexion -> {
            connexion.serverCommands().flushDb();
            return null;
        });
        jdbc.sql("DELETE FROM rencontre").update();
    }

    @Test
    void should_close_encounter_nobody_came_back_to() {
        Participation oubliee = rencontreDepuis(Duration.ofHours(1));
        oublierEtat(oubliee.visiteurId());
        oublierEtat(oubliee.pairId());

        assertThat(fermer.fermer()).isEqualTo(1);

        assertThat(raisonFin(oubliee.rencontreId())).isEqualTo("ERREUR_SERVEUR");
        assertThat(fin(oubliee.rencontreId()))
                .as("dernier signe de vie, et non l'heure du nettoyage")
                .isCloseTo(Instant.now().minus(file.dureeEtat()), within(30, ChronoUnit.SECONDS));
        assertThat(participantsPresents(oubliee.rencontreId())).isZero();
        assertThat(fermer.fermer()).as("rejouable").isZero();
    }

    @Test
    void should_not_touch_call_in_progress_even_when_only_one_person_is_known() {
        Participation enCours = rencontreDepuis(Duration.ofHours(1));
        oublierEtat(enCours.pairId());

        assertThat(fermer.fermer()).isZero();

        assertThat(raisonFin(enCours.rencontreId())).isNull();
    }

    @Test
    void should_close_old_encounter_when_person_is_now_in_another_one() {
        Participation ancienne = rencontreDepuis(Duration.ofHours(1));
        oublierEtat(ancienne.visiteurId());
        oublierEtat(ancienne.pairId());
        file.apparier(ancienne.visiteurId(), RECHERCHE, UUID.randomUUID());
        file.apparier(UUID.randomUUID(), RECHERCHE, UUID.randomUUID()).orElseThrow();

        assertThat(fermer.fermer()).isEqualTo(1);
    }

    @Test
    void should_leave_encounter_that_just_started() {
        Participation recente = rencontreDepuis(Duration.ofSeconds(30));
        oublierEtat(recente.visiteurId());
        oublierEtat(recente.pairId());

        assertThat(fermer.fermer()).isZero();
    }

    private Participation rencontreDepuis(Duration age) {
        file.apparier(UUID.randomUUID(), RECHERCHE, UUID.randomUUID());
        Participation participation = file.apparier(UUID.randomUUID(), RECHERCHE, UUID.randomUUID()).orElseThrow();
        rencontres.enregistrer(participation, Instant.now().minus(age));
        return participation;
    }

    private void oublierEtat(UUID visiteurId) {
        redis.delete("jokko:etat:" + visiteurId);
    }

    private String raisonFin(UUID rencontreId) {
        return (String) jdbc.sql("SELECT raison_fin FROM rencontre WHERE id = ?")
                .param(rencontreId).query().singleRow().get("raison_fin");
    }

    private Instant fin(UUID rencontreId) {
        return jdbc.sql("SELECT terminee_le FROM rencontre WHERE id = ?")
                .param(rencontreId).query(OffsetDateTime.class).single().withOffsetSameInstant(ZoneOffset.UTC).toInstant();
    }

    private int participantsPresents(UUID rencontreId) {
        return jdbc.sql("SELECT count(*) FROM participant_rencontre WHERE rencontre_id = ? AND quitte_le IS NULL")
                .param(rencontreId).query(Integer.class).single();
    }
}
