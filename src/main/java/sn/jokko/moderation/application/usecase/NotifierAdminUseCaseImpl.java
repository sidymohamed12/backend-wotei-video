package sn.jokko.moderation.application.usecase;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.moderation.application.service.MessageSignalements;
import sn.jokko.moderation.domain.model.ANotifier;
import sn.jokko.moderation.domain.port.in.NotifierAdminUseCase;
import sn.jokko.moderation.domain.port.out.DecisionRepository;
import sn.jokko.moderation.domain.port.out.DossierRepository;
import sn.jokko.shared.domain.port.out.MessageAdminPort;

@Service
@RequiredArgsConstructor
public class NotifierAdminUseCaseImpl implements NotifierAdminUseCase {

    private final DossierRepository dossiers;
    private final DecisionRepository decisions;
    private final MessageSignalements redaction;
    private final MessageAdminPort messages;
    private final Clock clock;

    /** Marqué après l'envoi : au pire un doublon, jamais une alerte perdue. */
    @Override
    public void notifier() {
        ANotifier nouveautes = dossiers.aNotifier(clock.instant());
        if (nouveautes.vide()) {
            return;
        }
        messages.envoyerAlerte(redaction.rediger(nouveautes));
        decisions.marquerNotifies(nouveautes, clock.instant());
    }
}
