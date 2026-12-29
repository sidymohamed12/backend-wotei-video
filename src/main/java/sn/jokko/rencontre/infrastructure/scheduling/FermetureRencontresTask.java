package sn.jokko.rencontre.infrastructure.scheduling;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sn.jokko.rencontre.domain.port.in.FermerRencontresAbandonneesUseCase;

@Component
@RequiredArgsConstructor
public class FermetureRencontresTask {

    private final FermerRencontresAbandonneesUseCase fermerRencontres;

    @Scheduled(fixedDelayString = "${app.rencontre.delai-fermeture}")
    @SchedulerLock(name = "fermeture-rencontres", lockAtMostFor = "PT2M")
    public void fermer() {
        fermerRencontres.fermer();
    }
}
