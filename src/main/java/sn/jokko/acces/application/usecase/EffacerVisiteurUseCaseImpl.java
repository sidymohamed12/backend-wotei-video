package sn.jokko.acces.application.usecase;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import sn.jokko.acces.domain.exception.RencontreRecenteException;
import sn.jokko.acces.domain.exception.SuspensionEnCoursException;
import sn.jokko.acces.domain.port.in.EffacerVisiteurUseCase;
import sn.jokko.acces.domain.port.out.VisiteurRepository;
import sn.jokko.shared.domain.event.VisiteurEfface;
import sn.jokko.shared.domain.port.out.SignalablePort;
import sn.jokko.shared.domain.port.out.SuspensionPort;

/**
 * Effacement demandé par le visiteur (ADR 0008). Les signalements et les suspensions passées restent, pour leur
 * durée habituelle : les effacer permettrait d'échapper à la modération.
 */
@Service
@RequiredArgsConstructor
public class EffacerVisiteurUseCaseImpl implements EffacerVisiteurUseCase {

    private final VisiteurRepository visiteurs;
    private final SuspensionPort suspensions;
    private final SignalablePort signalables;
    private final ApplicationEventPublisher evenements;

    /** Sans transaction : le visiteur part en dernier, donc un échec en route laisse la demande rejouable. */
    @Override
    public void effacer(UUID visiteurId) {
        if (visiteurs.trouver(visiteurId).isEmpty()) {
            return;
        }
        if (suspensions.suspenduJusqua(visiteurId).isPresent()) {
            throw new SuspensionEnCoursException();
        }
        if (signalables.estSignalable(visiteurId)) {
            throw new RencontreRecenteException();
        }
        evenements.publishEvent(new VisiteurEfface(visiteurId));
        visiteurs.supprimer(visiteurId);
    }
}
