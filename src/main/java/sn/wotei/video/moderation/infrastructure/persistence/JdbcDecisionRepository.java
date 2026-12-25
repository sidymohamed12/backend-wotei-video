package sn.wotei.video.moderation.infrastructure.persistence;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sn.wotei.video.moderation.domain.command.DeciderCommand;
import sn.wotei.video.moderation.domain.command.TraiterAlerteCommand;
import sn.wotei.video.moderation.domain.model.ANotifier;
import sn.wotei.video.moderation.domain.model.AlerteResume;
import sn.wotei.video.moderation.domain.model.Decision;
import sn.wotei.video.moderation.domain.port.out.DecisionRepository;

@Repository
@RequiredArgsConstructor
public class JdbcDecisionRepository implements DecisionRepository {

    private static final String DATE = "date";
    private static final String IDS = "ids";

    private final JdbcClient jdbc;

    @Override
    public boolean traiter(TraiterAlerteCommand command, Instant date) {
        return jdbc.sql("""
                        UPDATE signalement SET traite_le = ?, note = ?, gel = ?
                        WHERE id = ? AND gel AND traite_le IS NULL""")
                .params(date(date), command.note(), command.conserver(), command.alerteId())
                .update() == 1;
    }

    @Override
    @Transactional
    public boolean decider(DeciderCommand command, Instant date) {
        int lignes = jdbc.sql("""
                        UPDATE contestation SET statut = ?, note = ?, decidee_le = ?
                        WHERE id = ? AND statut = 'OUVERTE'""")
                .params(command.decision().name(), command.note(), date(date), command.contestationId())
                .update();
        if (lignes == 1 && command.decision() == Decision.ANNULEE) {
            jdbc.sql("""
                            UPDATE sanction SET levee_le = ?
                            WHERE id = (SELECT sanction_id FROM contestation WHERE id = ?)""")
                    .params(date(date), command.contestationId())
                    .update();
        }
        return lignes == 1;
    }

    @Override
    public void journaliser(String action, UUID cibleId, Instant date) {
        jdbc.sql("INSERT INTO journal_admin (action, cible_id, fait_le) VALUES (?, ?, ?)")
                .params(action, cibleId, date(date))
                .update();
    }

    @Override
    @Transactional
    public void marquerNotifies(ANotifier nouveautes, Instant date) {
        marquer("UPDATE signalement SET notifie_le = :date WHERE id IN (:ids)",
                nouveautes.alertes().stream().map(AlerteResume::id).toList(), date);
        marquer("UPDATE contestation SET notifiee_le = :date WHERE id IN (:ids)", nouveautes.contestations(), date);
    }

    private void marquer(String sql, List<UUID> ids, Instant date) {
        if (!ids.isEmpty()) {
            jdbc.sql(sql).param(DATE, date(date)).param(IDS, ids).update();
        }
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
