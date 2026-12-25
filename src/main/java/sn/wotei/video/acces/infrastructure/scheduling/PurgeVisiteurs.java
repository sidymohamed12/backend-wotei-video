package sn.wotei.video.acces.infrastructure.scheduling;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sn.wotei.video.shared.infrastructure.retention.RetentionProperties;
import sn.wotei.video.shared.infrastructure.retention.SuppressionParLots;

@Component
@RequiredArgsConstructor
public class PurgeVisiteurs {

    private static final String INACTIFS = """
            DELETE FROM visiteur WHERE id IN (
                SELECT id FROM visiteur WHERE vu_le < :limite LIMIT :lot)""";

    private final SuppressionParLots suppression;
    private final RetentionProperties retention;

    /** Une suspension dure 30 jours au plus : elle est finie bien avant qu'un visiteur soit jugé inactif. */
    @Scheduled(cron = "${app.retention.cron}", zone = "${app.timezone}")
    @SchedulerLock(name = "purge-visiteurs")
    public void purger() {
        suppression.supprimer("visiteurs", INACTIFS, retention.visiteurInactif());
    }
}
