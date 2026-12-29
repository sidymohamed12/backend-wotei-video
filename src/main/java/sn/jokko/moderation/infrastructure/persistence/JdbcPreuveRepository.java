package sn.jokko.moderation.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.moderation.domain.command.ReexaminerCommand;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.PreuveGelee;
import sn.jokko.moderation.domain.port.out.PreuveRepository;
import sn.jokko.shared.domain.model.Tranche;

/** Les preuves gelées sont rares : un index partiel suffit, même avec la date calculée. */
@Repository
@RequiredArgsConstructor
public class JdbcPreuveRepository implements PreuveRepository {

    private static final String DERNIERE_DECISION = "coalesce(reexaminee_le, traite_le, cree_le)";

    private final JdbcClient jdbc;

    @Override
    public Tranche<PreuveGelee> lister(int page, Duration conservation) {
        List<PreuveGelee> elements = jdbc.sql("SELECT id, motif, cree_le, traite_le IS NOT NULL AS traitee, "
                        + DERNIERE_DECISION + " AS decidee_le FROM signalement WHERE gel"
                        + " ORDER BY decidee_le, id LIMIT ? OFFSET ?")
                .params(Tranche.TAILLE, Tranche.decalage(page))
                .query((ligne, numero) -> new PreuveGelee(
                        ligne.getObject("id", UUID.class), Motif.valueOf(ligne.getString("motif")),
                        instant(ligne, "cree_le"), ligne.getBoolean("traitee"),
                        instant(ligne, "decidee_le").plus(conservation)))
                .list();
        long total = jdbc.sql("SELECT count(*) FROM signalement WHERE gel").query(Long.class).single();
        return new Tranche<>(elements, page, total);
    }

    @Override
    public List<Instant> echeances(Instant decideesAvant, Duration conservation) {
        return jdbc.sql("SELECT " + DERNIERE_DECISION + " AS decidee_le FROM signalement WHERE gel AND "
                        + DERNIERE_DECISION + " < ? ORDER BY decidee_le")
                .param(decideesAvant.atOffset(ZoneOffset.UTC))
                .query((ligne, numero) -> instant(ligne, "decidee_le").plus(conservation))
                .list();
    }

    @Override
    public boolean reexaminer(ReexaminerCommand command, Instant date) {
        return jdbc.sql("""
                        UPDATE signalement SET gel = ?, reexaminee_le = ?, note_reexamen = ?
                        WHERE id = ? AND gel AND traite_le IS NOT NULL""")
                .params(command.conserver(), date.atOffset(ZoneOffset.UTC), command.note(), command.preuveId())
                .update() == 1;
    }

    private static Instant instant(ResultSet ligne, String colonne) throws SQLException {
        return ligne.getObject(colonne, OffsetDateTime.class).toInstant();
    }
}
