package sn.jokko.moderation.domain.port.in;

import sn.jokko.moderation.domain.command.DeciderCommand;
import sn.jokko.moderation.domain.command.TraiterAlerteCommand;

public interface DeciderUseCase {

    void traiterAlerte(TraiterAlerteCommand command);

    void deciderContestation(DeciderCommand command);
}
