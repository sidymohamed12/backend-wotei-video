package sn.wotei.video.rencontre.infrastructure.scheduling;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sn.wotei.video.shared.infrastructure.retention.SuppressionParLots;

@Component
@RequiredArgsConstructor
public class PurgeRencontres {

    /** Chaque pays fixe sa durée de conservation. */
    private static final String ANCIENNES = """
            DELETE FROM rencontre WHERE id IN (
                SELECT r.id FROM rencontre r JOIN politique_pays p ON p.code = r.pays
                WHERE r.demarree_le < CAST(:limite AS timestamptz) - make_interval(days => p.retention_rencontres_jours)
                LIMIT :lot)""";

    private final SuppressionParLots suppression;

    @Scheduled(cron = "${app.retention.cron}", zone = "${app.timezone}")
    @SchedulerLock(name = "purge-rencontres")
    public void purger() {
        suppression.supprimer("rencontres", ANCIENNES, Duration.ZERO);
    }
}
