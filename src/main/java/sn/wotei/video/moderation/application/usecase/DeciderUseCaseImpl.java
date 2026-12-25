package sn.wotei.video.moderation.application.usecase;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import sn.wotei.video.moderation.application.service.EnregistrementDecision;
import sn.wotei.video.moderation.domain.command.DeciderCommand;
import sn.wotei.video.moderation.domain.command.TraiterAlerteCommand;
import sn.wotei.video.moderation.domain.port.in.DeciderUseCase;
import sn.wotei.video.shared.domain.event.SanctionPrononcee;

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
