package sn.jokko.moderation.application.usecase;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import sn.jokko.moderation.application.service.EnregistrementDecision;
import sn.jokko.moderation.domain.command.DeciderCommand;
import sn.jokko.moderation.domain.command.TraiterAlerteCommand;
import sn.jokko.moderation.domain.port.in.DeciderUseCase;
import sn.jokko.shared.domain.event.SanctionPrononcee;

/** Sans transaction : l'événement part une fois la décision enregistrée, comme pour un signalement. */
@Service
@RequiredArgsConstructor
public class DeciderUseCaseImpl implements DeciderUseCase {

    private final EnregistrementDecision enregistrement;
    private final ApplicationEventPublisher evenements;

    @Override
    public void traiterAlerte(TraiterAlerteCommand command) {
        enregistrement.traiter(command).ifPresent(sanction ->
                evenements.publishEvent(new SanctionPrononcee(sanction.visiteurId(), sanction.fin())));
    }

    @Override
    public void deciderContestation(DeciderCommand command) {
        enregistrement.decider(command);
    }
}
