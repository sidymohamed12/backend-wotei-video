package sn.jokko.rencontre.application.listener;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import sn.jokko.rencontre.domain.port.in.QuitterUseCase;
import sn.jokko.rencontre.domain.port.out.NotificationRencontrePort;
import sn.jokko.rencontre.domain.port.out.RencontreRepository;
import sn.jokko.shared.domain.event.VisiteurEfface;

/** Oublie un visiteur : sa connexion ouverte dans un autre onglet, sa place dans la file et ses rencontres. */
@Component
@RequiredArgsConstructor
public class EffacementListener {

    private final QuitterUseCase quitter;
    private final NotificationRencontrePort notifications;
    private final RencontreRepository rencontres;

    @EventListener
    public void oublier(VisiteurEfface evenement) {
        quitter.deconnecter(evenement.visiteurId());
        notifications.oublier(evenement.visiteurId());
        rencontres.oublier(evenement.visiteurId());
    }
}
