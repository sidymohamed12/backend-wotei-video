package sn.wotei.video.moderation.domain.port.in;

import sn.wotei.video.moderation.domain.command.DeciderCommand;
import sn.wotei.video.moderation.domain.command.TraiterAlerteCommand;

public interface DeciderUseCase {

    void traiterAlerte(TraiterAlerteCommand command);

    void deciderContestation(DeciderCommand command);
}
