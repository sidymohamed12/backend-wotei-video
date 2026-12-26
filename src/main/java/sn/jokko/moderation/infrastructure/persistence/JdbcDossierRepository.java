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
            SELECT c.id, c.cree_le, c.texte, s.rang, s.debut, s.fin, s.visiteur_id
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
                               (SELECT count(*) FROM signalement a WHERE a.cible_id = g.cible_id) AS recus,
                               EXISTS (SELECT 1 FROM sanction s WHERE s.visiteur_id = g.cible_id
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
                        dossiersContre(ligne.getObject("visiteur_id", UUID.class), instant(ligne, "debut"))))
                .optional();
    }

    @Override
    public ANotifier aNotifier() {
        return new ANotifier(
                jdbc.sql(ALERTE + "WHERE gel AND notifie_le IS NULL ORDER BY cree_le LIMIT 500")
                        .query(JdbcDossierRepository::alerteResume).list(),
                jdbc.sql("SELECT id FROM contestation WHERE notifiee_le IS NULL ORDER BY cree_le LIMIT 500")
                        .query(UUID.class).list());
    }

    /** Signalements fiables reçus dans la période qui a mené à la sanction. */
    private List<Dossier> dossiersContre(UUID cibleId, Instant debutSanction) {
        Duration fenetre = politique.regles().fenetre();
        return jdbc.sql("""
                        SELECT id, motif, auteur_fiable, note_image, cree_le, cible_id FROM signalement
                        WHERE cible_id = ? AND auteur_fiable AND cree_le > ? AND cree_le <= ?
                        ORDER BY cree_le LIMIT 20""")
                .params(cibleId, date(debutSanction.minus(fenetre)), date(debutSanction))
                .query((ligne, numero) -> dossier(ligne))
                .list();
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
