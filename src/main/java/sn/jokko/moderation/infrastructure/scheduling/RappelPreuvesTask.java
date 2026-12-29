package sn.jokko.moderation.infrastructure.scheduling;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sn.jokko.moderation.domain.port.in.GererPreuvesUseCase;

@Component
@RequiredArgsConstructor
public class RappelPreuvesTask {

    private final GererPreuvesUseCase preuves;

    @Scheduled(cron = "${app.moderation.cron-rappel-preuves}", zone = "${app.timezone}")
    @SchedulerLock(name = "rappel-preuves")
    public void rappeler() {
        preuves.rappeler();
    }
}
