package sn.jokko.moderation.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.moderation.domain.model.ANotifier;
import sn.jokko.moderation.domain.model.AlerteDetail;
import sn.jokko.moderation.domain.model.AlerteResume;
import sn.jokko.moderation.domain.model.ContestationDetail;
import sn.jokko.moderation.domain.model.ContestationResume;
import sn.jokko.moderation.domain.model.Dossier;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.SignalementRecu;
import sn.jokko.moderation.domain.port.out.DossierRepository;
import sn.jokko.moderation.domain.service.PolitiqueSanction;

/** Les listes sont courtes et bornées. Le contenu du chat n'est lu qu'à l'ouverture d'un dossier. */
@Repository
@RequiredArgsConstructor
public class JdbcDossierRepository implements DossierRepository {

    private static final String CREE_LE = "cree_le";
    private static final String MOTIF = "motif";
    private static final String ALERTE = "SELECT id, motif, cree_le, traite_le IS NOT NULL AS traitee FROM signalement ";
    private static final String CONTESTATION = """
            SELECT c.id, c.cree_le, c.texte, c.sanction_id, s.rang, s.fin
            FROM contestation c JOIN sanction s ON s.id = c.sanction_id
            """;

    private final JdbcClient jdbc;
    private final PolitiqueSanction politique;

    @Override
    public List<AlerteResume> alertes(boolean traitees) {
        String filtre = traitees
                ? "WHERE traite_le IS NOT NULL ORDER BY traite_le DESC LIMIT 100"
                : "WHERE gel AND traite_le IS NULL ORDER BY cree_le DESC LIMIT 100";
        return jdbc.sql(ALERTE + filtre).query(JdbcDossierRepository::alerteResume).list();
    }

    @Override
    public Optional<AlerteDetail> alerte(UUID id, Instant date) {
        return jdbc.sql("""
                        SELECT g.id, g.motif, g.auteur_fiable, g.note_image, g.cree_le, g.cible_id, g.traite_le, g.note,
                               (SELECT count(*) FROM signalement a WHERE a.cible_id = g.cible_id OR a.cible_ip = g.cible_ip)
                                   AS recus,
                               EXISTS (SELECT 1 FROM sanction s WHERE (s.visiteur_id = g.cible_id OR s.ip = g.cible_ip)
                                       AND s.fin > :date AND s.levee_le IS NULL) AS suspendue
                        FROM signalement g WHERE g.id = :id AND (g.gel OR g.traite_le IS NOT NULL)""")
                .param("id", id)
                .param("date", date(date))
                .query((ligne, numero) -> new AlerteDetail(
                        dossier(ligne),
                        ligne.getLong("recus"),
                        ligne.getBoolean("suspendue"),
                        ligne.getObject("traite_le") != null,
                        ligne.getString("note")))
                .optional();
    }

    @Override
    public List<ContestationResume> contestationsOuvertes() {
        return jdbc.sql(CONTESTATION + "WHERE c.statut = 'OUVERTE' ORDER BY c.cree_le LIMIT 100")
                .query((ligne, numero) -> contestationResume(ligne))
                .list();
    }

    @Override
    public Optional<ContestationDetail> contestation(UUID id) {
        return jdbc.sql(CONTESTATION + "WHERE c.id = ?")
                .param(id)
                .query((ligne, numero) -> new ContestationDetail(
                        contestationResume(ligne),
                        ligne.getString("texte"),
                        dossiersContre(ligne.getObject("sanction_id", UUID.class))))
                .optional();
    }

    @Override
    public ANotifier aNotifier(Instant date) {
        return new ANotifier(
                jdbc.sql("""
                                SELECT g.id, g.motif, g.note_image, g.cree_le,
                                       (SELECT count(*) FROM signalement a
                                        WHERE a.cible_id = g.cible_id OR a.cible_ip = g.cible_ip) AS recus,
                                       (SELECT max(s.fin) FROM sanction s
                                        WHERE (s.visiteur_id = g.cible_id OR s.ip = g.cible_ip)
                                          AND s.fin > :date AND s.levee_le IS NULL) AS banni_jusqua
                                FROM signalement g WHERE g.notifie_le IS NULL ORDER BY g.cree_le LIMIT 500""")
                        .param("date", date(date))
                        .query(JdbcDossierRepository::signalementRecu).list(),
                jdbc.sql("SELECT id FROM contestation WHERE notifiee_le IS NULL ORDER BY cree_le LIMIT 500")
                        .query(UUID.class).list());
    }

    /** Signalements reçus dans la période qui a mené à la sanction, contre la personne ou son adresse IP. */
    private List<Dossier> dossiersContre(UUID sanctionId) {
        Duration fenetre = politique.regles().fenetre();
        return jdbc.sql("""
                        SELECT g.id, g.motif, g.auteur_fiable, g.note_image, g.cree_le, g.cible_id
                        FROM signalement g JOIN sanction s ON g.cible_id = s.visiteur_id OR g.cible_ip = s.ip
                        WHERE s.id = :sanction AND g.cree_le <= s.debut
                          AND g.cree_le > s.debut - make_interval(secs => :fenetre)
                        ORDER BY g.cree_le LIMIT 20""")
                .param("sanction", sanctionId)
                .param("fenetre", fenetre.toSeconds())
                .query((ligne, numero) -> dossier(ligne))
                .list();
    }

    private static SignalementRecu signalementRecu(ResultSet ligne, int numero) throws SQLException {
        OffsetDateTime banniJusqua = ligne.getObject("banni_jusqua", OffsetDateTime.class);
        return new SignalementRecu(ligne.getObject("id", UUID.class), Motif.valueOf(ligne.getString(MOTIF)),
                ligne.getObject("note_image") != null, instant(ligne, CREE_LE), ligne.getLong("recus"),
                banniJusqua == null ? null : banniJusqua.toInstant());
    }

    private Dossier dossier(ResultSet ligne) throws SQLException {
        UUID id = ligne.getObject("id", UUID.class);
        UUID cibleId = ligne.getObject("cible_id", UUID.class);
        return new Dossier(id, Motif.valueOf(ligne.getString(MOTIF)), ligne.getBoolean("auteur_fiable"),
                ligne.getObject("note_image", Double.class), instant(ligne, CREE_LE), cibleId, messages(id, cibleId));
    }

    private List<Dossier.Message> messages(UUID signalementId, UUID cibleId) {
        return jdbc.sql("""
                        SELECT auteur_id, texte, envoye_le FROM message_signale
                        WHERE signalement_id = ? ORDER BY rang""")
                .param(signalementId)
                .query((ligne, numero) -> new Dossier.Message(
                        cibleId.equals(ligne.getObject("auteur_id", UUID.class)),
                        ligne.getString("texte"),
                        instant(ligne, "envoye_le")))
                .list();
    }

    private static AlerteResume alerteResume(ResultSet ligne, int numero) throws SQLException {
        return new AlerteResume(ligne.getObject("id", UUID.class), Motif.valueOf(ligne.getString(MOTIF)),
                instant(ligne, CREE_LE), ligne.getBoolean("traitee"));
    }

    private static ContestationResume contestationResume(ResultSet ligne) throws SQLException {
        return new ContestationResume(ligne.getObject("id", UUID.class), instant(ligne, CREE_LE),
                ligne.getInt("rang"), instant(ligne, "fin"));
    }

    private static Instant instant(ResultSet ligne, String colonne) throws SQLException {
        return ligne.getObject(colonne, OffsetDateTime.class).toInstant();
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
