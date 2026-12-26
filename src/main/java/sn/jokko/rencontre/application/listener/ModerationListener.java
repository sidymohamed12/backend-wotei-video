package sn.jokko.rencontre.application.listener;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import sn.jokko.rencontre.domain.model.RaisonFin;
import sn.jokko.rencontre.domain.port.in.TerminerRencontreUseCase;
import sn.jokko.rencontre.domain.port.out.NotificationRencontrePort;
import sn.jokko.shared.domain.event.PersonneSignalee;
import sn.jokko.shared.domain.event.SanctionPrononcee;
import sn.jokko.shared.domain.event.SignalementEnregistre;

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
    public void prevenir(PersonneSignalee evenement) {
        notifications.prevenirSignalement(evenement.visiteurId());
    }

    @EventListener
    public void couper(SanctionPrononcee evenement) {
        notifications.suspendre(evenement.visiteurId(), evenement.fin());
    }
}
