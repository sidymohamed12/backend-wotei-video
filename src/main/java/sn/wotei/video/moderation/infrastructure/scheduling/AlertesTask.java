package sn.wotei.video.moderation.infrastructure.scheduling;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sn.wotei.video.moderation.domain.port.in.NotifierAdminUseCase;

/** Chaque minute. Si Telegram ne répond pas, l'essai suivant reprend les mêmes alertes. */
@Component
@RequiredArgsConstructor
public class AlertesTask {

    private final NotifierAdminUseCase notifierAdmin;

    @Scheduled(fixedDelayString = "${app.moderation.delai-alertes}")
    @SchedulerLock(name = "alertes-admin", lockAtMostFor = "PT2M")
    public void notifier() {
        notifierAdmin.notifier();
    }
}
