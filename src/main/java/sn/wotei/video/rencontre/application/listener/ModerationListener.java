package sn.wotei.video.rencontre.application.listener;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import sn.wotei.video.rencontre.domain.model.RaisonFin;
import sn.wotei.video.rencontre.domain.port.in.TerminerRencontreUseCase;
import sn.wotei.video.rencontre.domain.port.out.NotificationRencontrePort;
import sn.wotei.video.shared.domain.event.SanctionPrononcee;
import sn.wotei.video.shared.domain.event.SignalementEnregistre;

/** Applique les décisions de la modération, une fois qu'elles sont enregistrées. */
@Component
@RequiredArgsConstructor
public class ModerationListener {

    private final TerminerRencontreUseCase terminerRencontre;
    private final NotificationRencontrePort notifications;

    @EventListener
    public void terminer(SignalementEnregistre evenement) {
        terminerRencontre.terminer(evenement.auteurId(), evenement.rencontreId(), RaisonFin.SIGNALEMENT);
    }

    @EventListener
    public void couper(SanctionPrononcee evenement) {
        notifications.suspendre(evenement.visiteurId(), evenement.fin());
    }
}
