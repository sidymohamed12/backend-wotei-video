package sn.jokko.moderation.application.usecase;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import sn.jokko.moderation.application.service.EnregistrementBannissement;
import sn.jokko.moderation.domain.command.BannirCommand;
import sn.jokko.moderation.domain.command.LeverCommand;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.port.in.GererBannissementUseCase;
import sn.jokko.shared.domain.event.SanctionPrononcee;

/** Sans transaction : la personne n'est coupée qu'une fois le bannissement enregistré. */
@Service
@RequiredArgsConstructor
public class GererBannissementUseCaseImpl implements GererBannissementUseCase {

    private final EnregistrementBannissement enregistrement;
    private final ApplicationEventPublisher evenements;

    @Override
    public UUID bannir(BannirCommand command) {
        Sanction sanction = enregistrement.bannir(command);
        evenements.publishEvent(new SanctionPrononcee(sanction.visiteurId(), sanction.fin()));
        return sanction.id();
    }

    @Override
    public void lever(LeverCommand command) {
        enregistrement.lever(command);
    }
}
