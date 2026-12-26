package sn.jokko.administration.infrastructure.persistence;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.administration.domain.model.Statistiques;
import sn.jokko.administration.domain.model.Statistiques.Jour;
import sn.jokko.administration.domain.model.Statistiques.ParMotif;
import sn.jokko.administration.domain.model.Statistiques.ParPays;
import sn.jokko.administration.domain.model.Statistiques.Situation;
import sn.jokko.administration.domain.port.out.StatistiquesRepository;

/** Lit les tables des autres modules, sans jamais y écrire. Rend des nombres, jamais un identifiant. */
@Repository
@RequiredArgsConstructor
public class JdbcStatistiquesRepository implements StatistiquesRepository {

    private static final String DEBUT = "debut";
    private static final String NOMBRE = "nombre";

    private static final String SITUATION = """
            SELECT (SELECT count(*) FROM participant_rencontre WHERE quitte_le IS NULL) AS en_appel,
                   (SELECT count(*) FROM sanction WHERE fin > :date AND levee_le IS NULL) AS bannissements,
                   (SELECT count(*) FROM signalement WHERE gel AND traite_le IS NULL) AS alertes,
                   (SELECT count(*) FROM contestation WHERE statut = 'OUVERTE') AS contestations""";

    /** Les jours sans activité sont rendus avec des zéros. */
    private static final String JOURS = """
            SELECT CAST(j.debut AS date) AS jour,
                   (SELECT count(*) FROM visiteur v WHERE v.cree_le >= b.debut AND v.cree_le < b.fin) AS visiteurs,
                   (SELECT count(*) FROM rencontre r WHERE r.demarree_le >= b.debut AND r.demarree_le < b.fin)
                       AS rencontres,
                   (SELECT count(*) FROM signalement g WHERE g.cree_le >= b.debut AND g.cree_le < b.fin) AS signalements,
                   (SELECT count(*) FROM sanction s WHERE s.debut >= b.debut AND s.debut < b.fin) AS bannissements
            FROM generate_series(CAST(:premier AS timestamp), CAST(:dernier AS timestamp), INTERVAL '1 day') AS j (debut)
            CROSS JOIN LATERAL (SELECT j.debut AT TIME ZONE :zone AS debut,
                                       (j.debut + INTERVAL '1 day') AT TIME ZONE :zone AS fin) AS b
            ORDER BY j.debut""";

    private static final String MOTIFS = """
            SELECT motif, count(*) AS nombre FROM signalement WHERE cree_le >= :debut
            GROUP BY motif ORDER BY nombre DESC, motif""";

    private static final String PAYS = """
            SELECT p.code, p.nom, count(*) AS nombre
            FROM visiteur v JOIN politique_pays p ON p.code = v.pays
            WHERE v.cree_le >= :debut
            GROUP BY p.code, p.nom ORDER BY nombre DESC, p.nom LIMIT 10""";

    private final JdbcClient jdbc;
    private final Clock clock;

    @Override
    public Statistiques calculer(LocalDate premier, Instant maintenant) {
        OffsetDateTime debut = date(premier.atStartOfDay(clock.getZone()).toInstant());
        return new Statistiques(situation(maintenant), jours(premier, maintenant), motifs(debut), pays(debut));
    }

    private Situation situation(Instant maintenant) {
        return jdbc.sql(SITUATION)
                .param("date", date(maintenant))
                .query((ligne, numero) -> new Situation(ligne.getLong("en_appel"), ligne.getLong("bannissements"),
                        ligne.getLong("alertes"), ligne.getLong("contestations")))
                .single();
    }

    private List<Jour> jours(LocalDate premier, Instant maintenant) {
        return jdbc.sql(JOURS)
                .param("premier", premier)
                .param("dernier", LocalDate.ofInstant(maintenant, clock.getZone()))
                .param("zone", clock.getZone().getId())
                .query((ligne, numero) -> new Jour(ligne.getObject("jour", LocalDate.class),
                        ligne.getLong("visiteurs"), ligne.getLong("rencontres"),
                        ligne.getLong("signalements"), ligne.getLong("bannissements")))
                .list();
    }

    private List<ParMotif> motifs(OffsetDateTime debut) {
        return jdbc.sql(MOTIFS)
                .param(DEBUT, debut)
                .query((ligne, numero) -> new ParMotif(ligne.getString("motif"), ligne.getLong(NOMBRE)))
                .list();
    }

    private List<ParPays> pays(OffsetDateTime debut) {
        return jdbc.sql(PAYS)
                .param(DEBUT, debut)
                .query((ligne, numero) -> new ParPays(
                        ligne.getString("code"), ligne.getString("nom"), ligne.getLong(NOMBRE)))
                .list();
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
