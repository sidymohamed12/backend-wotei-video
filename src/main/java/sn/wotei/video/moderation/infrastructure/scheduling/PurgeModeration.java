package sn.wotei.video.moderation.infrastructure.scheduling;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sn.wotei.video.shared.infrastructure.retention.RetentionProperties;
import sn.wotei.video.shared.infrastructure.retention.SuppressionParLots;

@Component
@RequiredArgsConstructor
public class PurgeModeration {

    /** Une contestation encore ouverte garde la sanction, donc ses preuves, jusqu'à la décision. */
    private static final String SANCTIONS = """
            DELETE FROM sanction WHERE id IN (
                SELECT s.id FROM sanction s
                WHERE s.fin < :limite AND NOT EXISTS (
                    SELECT 1 FROM contestation c WHERE c.sanction_id = s.id AND c.statut = 'OUVERTE')
                LIMIT :lot)""";

    /** Jamais une preuve gelée, ni un signalement contre une personne qui a encore une sanction en mémoire. */
    private static final String SIGNALEMENTS = """
            DELETE FROM signalement WHERE id IN (
                SELECT g.id FROM signalement g
                WHERE g.cree_le < :limite AND NOT g.gel AND NOT EXISTS (
                    SELECT 1 FROM sanction s WHERE s.visiteur_id = g.cible_id)
                LIMIT :lot)""";

    private static final String JOURNAL = """
            DELETE FROM journal_admin WHERE id IN (
                SELECT id FROM journal_admin WHERE fait_le < :limite LIMIT :lot)""";

    private final SuppressionParLots suppression;
    private final RetentionProperties retention;

    /** Les sanctions d'abord : leur départ libère les signalements qui les ont provoquées. */
    @Scheduled(cron = "${app.retention.cron}", zone = "${app.timezone}")
    @SchedulerLock(name = "purge-moderation")
    public void purger() {
        suppression.supprimer("sanctions", SANCTIONS, retention.sanctionTerminee());
        suppression.supprimer("signalements", SIGNALEMENTS, retention.signalement());
        suppression.supprimer("journal", JOURNAL, retention.journalAdmin());
    }
}
