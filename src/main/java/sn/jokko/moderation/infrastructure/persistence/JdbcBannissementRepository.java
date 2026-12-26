package sn.jokko.moderation.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sn.jokko.moderation.domain.command.LeverCommand;
import sn.jokko.moderation.domain.model.Bannissement;
import sn.jokko.moderation.domain.model.BannissementDetail;
import sn.jokko.moderation.domain.port.out.BannissementRepository;
import sn.jokko.moderation.domain.port.out.DossierRepository;
import sn.jokko.shared.domain.model.Tranche;

@Repository
@RequiredArgsConstructor
public class JdbcBannissementRepository implements BannissementRepository {

    private static final String ID = "id";
    private static final String DATE = "date";
    private static final String NOTE = "note";
    private static final String BANNISSEMENT = """
            SELECT s.id, s.rang, s.debut, s.fin, s.levee_le, s.par_admin, s.note, s.note_levee,
                   EXISTS (SELECT 1 FROM contestation c WHERE c.sanction_id = s.id AND c.statut = 'OUVERTE') AS contestee
            FROM sanction s
            """;
    private static final String EN_COURS = "WHERE s.fin > :date AND s.levee_le IS NULL";
    private static final String TERMINES = "WHERE (s.fin <= :date OR s.levee_le IS NOT NULL)";

    /** Vide si le bannissement choisi n'est plus en cours. */
    private static final String A_LEVER = """
            SELECT s.id FROM sanction s JOIN sanction choisie ON choisie.visiteur_id = s.visiteur_id
            WHERE choisie.id = :id AND choisie.fin > :date AND choisie.levee_le IS NULL
              AND s.fin > :date AND s.levee_le IS NULL""";

    private final JdbcClient jdbc;
    private final DossierRepository dossiers;

    @Override
    public Tranche<Bannissement> lister(boolean enCours, int page, Instant date) {
        String filtre = enCours ? EN_COURS : TERMINES;
        List<Bannissement> elements = jdbc.sql(
                        BANNISSEMENT + filtre + " ORDER BY s.debut DESC, s.id LIMIT :taille OFFSET :decalage")
                .param(DATE, date(date))
                .param("taille", Tranche.TAILLE)
                .param("decalage", Tranche.decalage(page))
                .query((ligne, numero) -> bannissement(ligne))
                .list();
        long total = jdbc.sql("SELECT count(*) FROM sanction s " + filtre)
                .param(DATE, date(date)).query(Long.class).single();
        return new Tranche<>(elements, page, total);
    }

    @Override
    public Optional<BannissementDetail> trouver(UUID id) {
        return jdbc.sql(BANNISSEMENT + "WHERE s.id = :id")
                .param(ID, id)
                .query((ligne, numero) -> new BannissementDetail(bannissement(ligne), ligne.getString(NOTE),
                        ligne.getString("note_levee"), dossiers.dossiersContre(id)))
                .optional();
    }

    @Override
    public void motiver(UUID id, String note) {
        jdbc.sql("UPDATE sanction SET par_admin = TRUE, note = :note WHERE id = :id")
                .param(NOTE, note).param(ID, id).update();
    }

    /** La contestation d'abord, dans le même ordre qu'une décision, pour ne jamais se bloquer l'un l'autre. */
    @Override
    @Transactional
    public boolean lever(LeverCommand command, Instant date) {
        lever("""
                UPDATE contestation SET statut = 'ANNULEE', note = :note, decidee_le = :date
                WHERE statut = 'OUVERTE' AND sanction_id IN (%s)""", command, date);
        return lever("""
                UPDATE sanction SET levee_le = :date, note_levee = :note
                WHERE levee_le IS NULL AND id IN (%s)""", command, date) > 0;
    }

    private int lever(String sql, LeverCommand command, Instant date) {
        return jdbc.sql(sql.formatted(A_LEVER))
                .param(ID, command.bannissementId())
                .param(NOTE, command.note())
                .param(DATE, date(date))
                .update();
    }

    private static Bannissement bannissement(ResultSet ligne) throws SQLException {
        OffsetDateTime leveeLe = ligne.getObject("levee_le", OffsetDateTime.class);
        return new Bannissement(
                ligne.getObject(ID, UUID.class),
                ligne.getInt("rang"),
                ligne.getObject("debut", OffsetDateTime.class).toInstant(),
                ligne.getObject("fin", OffsetDateTime.class).toInstant(),
                leveeLe == null ? null : leveeLe.toInstant(),
                ligne.getBoolean("par_admin"),
                ligne.getBoolean("contestee"));
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
